package com.qing.service.impl;

import com.baomidou.mybatisplus.service.impl.ServiceImpl;
import com.qing.config.RecommendationProperties;
import com.qing.dao.RecommendationDao;
import com.qing.dao.UserBehaviorDao;
import com.qing.domain.recommendation.BehaviorEvent;
import com.qing.domain.recommendation.Interaction;
import com.qing.domain.recommendation.OfflineEvaluator;
import com.qing.domain.recommendation.PreferenceDataset;
import com.qing.domain.recommendation.Recommendation;
import com.qing.domain.recommendation.RecommendationParameters;
import com.qing.entity.RecommendationEntity;
import com.qing.entity.MaterialEntity;
import com.qing.service.RecommendationResultStore;
import com.qing.service.RecommendationService;
import com.qing.utils.PictureResolver;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service("recommendationService")
@Slf4j
public class RecommendationServiceImpl extends ServiceImpl<RecommendationDao, RecommendationEntity> implements RecommendationService {
    private final RecommendationDao recommendationDao;
    private final UserBehaviorDao userBehaviorDao;
    private final RecommendationResultStore resultStore;
    private final RecommendationProperties properties;
    private final OfflineEvaluator offlineEvaluator = new OfflineEvaluator();
    private final AtomicLong idSequence = new AtomicLong(System.currentTimeMillis() * 1000);

    public RecommendationServiceImpl(RecommendationDao recommendationDao, UserBehaviorDao userBehaviorDao,
                                     RecommendationResultStore resultStore, RecommendationProperties properties) {
        this.recommendationDao = recommendationDao;
        this.userBehaviorDao = userBehaviorDao;
        this.resultStore = resultStore;
        this.properties = properties;
    }

    @Override
    public void generateRecommendations(Long userId) {
        if (userId == null) {
            return;
        }
        TrainingData trainingData = loadTrainingData(new Date());
        PreferenceDataset dataset = PreferenceDataset.build(trainingData.interactions, trainingData.catalog,
                trainingData.referenceTime, properties.getHalfLifeDays());
        List<RecommendationEntity> recommendations = entities(userId,
                dataset.recommend(userId, parameters(properties.getTopK())), trainingData.referenceTime);
        resultStore.publish(userId, UUID.randomUUID().toString().replace("-", ""), recommendations);
    }

    @Override
    public int regenerateAllRecommendations() {
        TrainingData trainingData = loadTrainingData(new Date());
        PreferenceDataset dataset = PreferenceDataset.build(trainingData.interactions, trainingData.catalog,
                trainingData.referenceTime, properties.getHalfLifeDays());
        RecommendationParameters parameters = parameters(properties.getTopK());
        List<Long> userIds = new ArrayList<>(recommendationDao.findActiveUserIds());
        userIds.addAll(dataset.userIds());
        userIds = userIds.stream().distinct().sorted().collect(Collectors.toList());
        int publishedUsers = 0;
        for (Long userId : userIds) {
            try {
                List<RecommendationEntity> recommendations = entities(userId,
                        dataset.recommend(userId, parameters), trainingData.referenceTime);
                resultStore.publish(userId, UUID.randomUUID().toString().replace("-", ""), recommendations);
                publishedUsers++;
            } catch (RuntimeException exception) {
                log.error("Recommendation publication failed for user {}; keeping the previous batch", userId, exception);
            }
        }
        return publishedUsers;
    }

    @Override
    public List<RecommendationEntity> getUserRecommendations(Long userId, Integer limit) {
        if (userId == null) {
            return Collections.emptyList();
        }
        int safeLimit = Math.max(1, Math.min(limit == null ? 10 : limit, 100));
        return recommendationDao.getUserRecommendations(userId, safeLimit);
    }

    @Override
    public List<RecommendationEntity> getCollaborativeRecommendations(Long userId, Integer limit) {
        TrainingData trainingData = loadTrainingData(new Date());
        PreferenceDataset dataset = PreferenceDataset.build(trainingData.interactions, trainingData.catalog,
                trainingData.referenceTime, properties.getHalfLifeDays());
        return entities(userId, dataset.recommend(userId,
                parameters(Math.max(1, Math.min(limit == null ? 20 : limit, 100)))), trainingData.referenceTime);
    }

    @Override
    public Map<String, Object> statistics() {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> aggregates = recommendationDao.aggregateStatistics();
        long userCount = number(aggregates.get("userCount"));
        long itemCount = number(aggregates.get("itemCount"));
        long behaviorCount = number(aggregates.get("behaviorCount"));
        long ratingCount = number(aggregates.get("ratingCount"));
        long interactionCount = number(aggregates.get("interactionCount"));
        long totalElements = userCount * itemCount;
        result.put("userCount", userCount);
        result.put("itemCount", itemCount);
        result.put("behaviorCount", behaviorCount);
        result.put("ratingCount", ratingCount);
        result.put("interactionCount", interactionCount);
        result.put("totalElements", totalElements);
        result.put("density", totalElements == 0 ? 0D : interactionCount * 100D / totalElements);
        return result;
    }

    @Override
    public Map<String, Object> offlineMetrics() {
        TrainingData trainingData = loadTrainingData(new Date());
        Map<String, Object> report = offlineEvaluator.evaluate(trainingData.interactions, trainingData.catalog,
                properties.getEvaluationK(), properties.getHalfLifeDays(), properties.getMinInteraction(),
                properties.isColdStartEnabled()).toMap();
        report.put("halfLifeDays", properties.getHalfLifeDays());
        report.put("deduplicationWindowMinutes", 5);
        return report;
    }

    @Override
    public List<Map<String, Object>> getMaterialRecommendations(Long userId, int limit, boolean refresh) {
        if (refresh || getUserRecommendations(userId, 1).isEmpty()) {
            generateRecommendations(userId);
        }
        List<RecommendationEntity> recommendations = getUserRecommendations(userId, Math.min(100, Math.max(1, limit)));
        List<Long> ids = recommendations.stream().map(RecommendationEntity::getResourceId).distinct().collect(Collectors.toList());
        if (ids.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, MaterialEntity> materials = recommendationDao.findMaterialsByIds(ids).stream()
                .collect(Collectors.toMap(MaterialEntity::getId, material -> material));
        double maxScore = recommendations.stream()
                .map(RecommendationEntity::getScore).filter(score -> score != null && score > 0)
                .mapToDouble(Double::doubleValue).max().orElse(0D);
        List<Map<String, Object>> result = new ArrayList<>();
        for (RecommendationEntity recommendation : recommendations) {
            MaterialEntity material = materials.get(recommendation.getResourceId());
            if (material == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("recommendId", recommendation.getId());
            item.put("resourceId", material.getId());
            item.put("resourceType", recommendation.getResourceType());
            item.put("score", recommendation.getScore());
            double rawScore = recommendation.getScore() == null ? 0D : Math.max(0D, recommendation.getScore());
            int matchPercent = maxScore > 0D ? (int) Math.round(rawScore / maxScore * 100D) : 0;
            item.put("matchPercent", Math.max(0, Math.min(100, matchPercent)));
            item.put("recommendType", recommendation.getRecommendType());
            item.put("title", material.getTitle());
            item.put("categoryName", material.getCategoryName());
            item.put("introduction", material.getIntroduction());
            item.put("picture", PictureResolver.resolveMaterialPicture(material.getTitle(), material.getCategoryName(), material.getPicture()));
            item.put("price", material.getPrice());
            item.put("downNum", material.getDownNum());
            result.add(item);
        }
        return result;
    }

    private TrainingData loadTrainingData(Date referenceTime) {
        List<BehaviorEvent> events = userBehaviorDao.aggregateMaterialInteractions(null);
        List<Interaction> interactions = new ArrayList<>(events.size());
        for (BehaviorEvent event : events) {
            double weight = event.getWeight() == null ? 0D : event.getWeight();
            interactions.add(new Interaction(event.getUserId(), event.getResourceId(), event.getBehaviorTime(), weight));
        }
        return new TrainingData(interactions, recommendationDao.findMaterialIds(), referenceTime);
    }

    private RecommendationParameters parameters(int limit) {
        return new RecommendationParameters(limit, properties.getMinInteraction(), 30,
                properties.getHalfLifeDays(), properties.isColdStartEnabled());
    }

    private List<RecommendationEntity> entities(Long userId, List<Recommendation> recommendations, Date referenceTime) {
        List<RecommendationEntity> result = new ArrayList<>(recommendations.size());
        for (Recommendation recommendation : recommendations) {
            RecommendationEntity entity = new RecommendationEntity();
            entity.setId(idSequence.incrementAndGet());
            entity.setUserId(userId);
            entity.setResourceId(recommendation.getResourceId());
            entity.setResourceType("material");
            entity.setScore(recommendation.getScore());
            entity.setRecommendTime(referenceTime);
            entity.setRecommendType(recommendation.getType());
            entity.setDelFlag("1");
            result.add(entity);
        }
        return result;
    }

    private long number(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private static class TrainingData {
        private final List<Interaction> interactions;
        private final List<Long> catalog;
        private final Date referenceTime;

        private TrainingData(List<Interaction> interactions, List<Long> catalog, Date referenceTime) {
            this.interactions = interactions;
            this.catalog = catalog;
            this.referenceTime = referenceTime;
        }
    }
}

package com.qing.service;

import com.qing.dao.RecommendationDao;
import com.qing.entity.RecommendationEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecommendationResultStore {
    private final RecommendationDao recommendationDao;

    public RecommendationResultStore(RecommendationDao recommendationDao) {
        this.recommendationDao = recommendationDao;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW, rollbackFor = Exception.class)
    public void publish(Long userId, String batchId, List<RecommendationEntity> recommendations) {
        String activeBatch = recommendationDao.findActiveBatchId(userId);
        if (!recommendations.isEmpty()) {
            for (RecommendationEntity recommendation : recommendations) {
                recommendation.setBatchId(batchId);
            }
            recommendationDao.insertBatch(recommendations);
        }
        recommendationDao.createBatch(batchId, userId);
        if (activeBatch != null) {
            recommendationDao.replacePreviousBatch(batchId, userId);
        }
        recommendationDao.activateBatch(batchId, recommendations.size());
        if (activeBatch != null) {
            recommendationDao.deleteInactiveUserRecommendations(batchId, userId);
        }
    }
}

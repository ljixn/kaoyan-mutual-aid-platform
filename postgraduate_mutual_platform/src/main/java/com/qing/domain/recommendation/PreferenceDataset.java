package com.qing.domain.recommendation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class PreferenceDataset {
    private final Map<Long, Map<Long, Double>> userVectors;
    private final Map<Long, Double> popularity;
    private final List<Long> catalog;

    public PreferenceDataset(Map<Long, Map<Long, Double>> userVectors,
                             Map<Long, Double> popularity, Collection<Long> catalog) {
        this.userVectors = userVectors;
        this.popularity = popularity;
        this.catalog = new ArrayList<>(catalog);
    }

    public static PreferenceDataset build(Collection<Interaction> interactions, Collection<Long> catalog,
                                          Date referenceTime, double halfLifeDays) {
        Map<Long, Map<Long, Double>> userVectors = new HashMap<>();
        Map<Long, Double> popularity = new HashMap<>();
        Set<Long> available = new HashSet<>(catalog);
        for (Interaction interaction : interactions) {
            if (interaction.getUserId() == null || !available.contains(interaction.getResourceId())
                    || interaction.getWeight() <= 0 || interaction.getOccurredAt() == null) {
                continue;
            }
            double decayedWeight = interaction.getWeight()
                    * BehaviorWeight.timeDecay(interaction.getOccurredAt(), referenceTime, halfLifeDays);
            if (decayedWeight <= 0 || !Double.isFinite(decayedWeight)) {
                continue;
            }
            userVectors.computeIfAbsent(interaction.getUserId(), key -> new HashMap<>())
                    .merge(interaction.getResourceId(), decayedWeight, Double::sum);
            popularity.merge(interaction.getResourceId(), decayedWeight, Double::sum);
        }
        return new PreferenceDataset(userVectors, popularity, catalog);
    }

    public Map<Long, Double> vectorOf(Long userId) {
        return userVectors.getOrDefault(userId, Collections.emptyMap());
    }

    public Set<Long> userIds() {
        return userVectors.keySet();
    }

    public List<Long> getCatalog() {
        return Collections.unmodifiableList(catalog);
    }

    public List<Recommendation> recommend(Long userId, RecommendationParameters parameters) {
        Set<Long> seen = new HashSet<>(vectorOf(userId).keySet());
        List<Recommendation> result = new ArrayList<>();
        if (vectorOf(userId).size() >= parameters.getMinInteractions() && !vectorOf(userId).isEmpty()) {
            result.addAll(collaborative(userId, parameters, seen));
        }
        if (result.size() < parameters.getLimit() && parameters.isColdStartEnabled()) {
            result.addAll(popular(userId, parameters.getLimit() - result.size(), seen));
        }
        return result;
    }

    public List<Recommendation> popular(Long userId, int limit, Collection<Long> excluded) {
        if (limit < 1) {
            return Collections.emptyList();
        }
        Set<Long> unavailable = new HashSet<>(excluded);
        unavailable.addAll(vectorOf(userId).keySet());
        Map<Long, Double> scores = new HashMap<>();
        for (Long resourceId : catalog) {
            if (!unavailable.contains(resourceId)) {
                scores.put(resourceId, popularity.getOrDefault(resourceId, 0D));
            }
        }
        return ranked(scores, limit, "popular");
    }

    private List<Recommendation> collaborative(Long userId, RecommendationParameters parameters, Set<Long> seen) {
        Map<Long, Double> target = vectorOf(userId);
        List<Map.Entry<Long, Double>> neighbors = new ArrayList<>();
        for (Map.Entry<Long, Map<Long, Double>> entry : userVectors.entrySet()) {
            if (!userId.equals(entry.getKey())) {
                double similarity = cosine(target, entry.getValue());
                if (similarity > 0) {
                    neighbors.add(new java.util.AbstractMap.SimpleImmutableEntry<>(entry.getKey(), similarity));
                }
            }
        }
        neighbors.sort(Map.Entry.<Long, Double>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey()));
        Map<Long, Double> scores = new HashMap<>();
        for (Map.Entry<Long, Double> neighbor : neighbors.subList(0, Math.min(parameters.getNeighborCount(), neighbors.size()))) {
            for (Map.Entry<Long, Double> preference : userVectors.get(neighbor.getKey()).entrySet()) {
                if (!seen.contains(preference.getKey())) {
                    scores.merge(preference.getKey(), neighbor.getValue() * preference.getValue(), Double::sum);
                }
            }
        }
        List<Recommendation> result = ranked(scores, parameters.getLimit(), "collaborative");
        for (Recommendation recommendation : result) {
            seen.add(recommendation.getResourceId());
        }
        return result;
    }

    private List<Recommendation> ranked(Map<Long, Double> scores, int limit, String type) {
        List<Recommendation> result = new ArrayList<>();
        scores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(limit)
                .forEach(entry -> result.add(new Recommendation(entry.getKey(), entry.getValue(), type)));
        return result;
    }

    private double cosine(Map<Long, Double> first, Map<Long, Double> second) {
        if (first.isEmpty() || second.isEmpty()) {
            return 0D;
        }
        double dot = 0D;
        for (Map.Entry<Long, Double> entry : first.entrySet()) {
            dot += entry.getValue() * second.getOrDefault(entry.getKey(), 0D);
        }
        double firstNorm = Math.sqrt(first.values().stream().mapToDouble(value -> value * value).sum());
        double secondNorm = Math.sqrt(second.values().stream().mapToDouble(value -> value * value).sum());
        return firstNorm == 0 || secondNorm == 0 ? 0D : dot / (firstNorm * secondNorm);
    }
}

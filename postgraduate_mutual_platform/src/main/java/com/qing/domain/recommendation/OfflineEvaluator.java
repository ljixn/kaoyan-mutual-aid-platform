package com.qing.domain.recommendation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class OfflineEvaluator {
    public EvaluationReport evaluate(Collection<Interaction> interactions, Collection<Long> catalog,
                                     int k, double halfLifeDays, int minInteractions, boolean coldStartEnabled) {
        List<Interaction> ordered = interactions.stream()
                .filter(interaction -> interaction.getOccurredAt() != null)
                .sorted(java.util.Comparator.comparing(Interaction::getOccurredAt)
                        .thenComparing(Interaction::getUserId).thenComparing(Interaction::getResourceId))
                .collect(Collectors.toList());
        if (ordered.size() < 2) {
            return EvaluationReport.empty(k, "至少需要两条带时间的行为才能进行时间切分");
        }
        int trainingSize = Math.max(1, (int) Math.floor(ordered.size() * 0.8D));
        trainingSize = Math.min(trainingSize, ordered.size() - 1);
        Date cutoff = ordered.get(trainingSize - 1).getOccurredAt();
        List<Interaction> training = new ArrayList<>();
        List<Interaction> testing = new ArrayList<>();
        for (Interaction interaction : ordered) {
            if (!interaction.getOccurredAt().after(cutoff)) {
                training.add(interaction);
            } else {
                testing.add(interaction);
            }
        }
        if (testing.isEmpty()) {
            return EvaluationReport.empty(k, "没有切分点之后的行为，无法评估");
        }
        Map<Long, Set<Long>> actual = testing.stream().collect(Collectors.groupingBy(Interaction::getUserId,
                Collectors.mapping(Interaction::getResourceId, Collectors.toSet())));
        Set<Long> available = new HashSet<>(catalog);
        Map<Long, Set<Long>> trainingUsers = training.stream().collect(Collectors.groupingBy(Interaction::getUserId,
                Collectors.mapping(Interaction::getResourceId, Collectors.toSet())));
        RecommendationParameters parameters = new RecommendationParameters(k, minInteractions, 30, halfLifeDays, coldStartEnabled);
        PreferenceDataset trainingData = PreferenceDataset.build(training, catalog, cutoff, halfLifeDays);
        MetricAccumulator collaborative = new MetricAccumulator();
        MetricAccumulator popular = new MetricAccumulator();
        long collaborativeNanos = 0L;
        long popularNanos = 0L;
        int coldUsers = 0;
        int insufficientCandidates = 0;
        int evaluatedUsers = 0;
        for (Map.Entry<Long, Set<Long>> entry : actual.entrySet()) {
            Long userId = entry.getKey();
            Set<Long> trainItems = trainingUsers.getOrDefault(userId, Collections.emptySet());
            Set<Long> expected = new HashSet<>(entry.getValue());
            expected.removeAll(trainItems);
            expected.retainAll(available);
            if (expected.isEmpty() || trainItems.isEmpty()) {
                if (trainItems.isEmpty()) {
                    coldUsers++;
                }
                continue;
            }
            long candidates = catalog.stream().filter(item -> !trainItems.contains(item)).count();
            if (candidates == 0) {
                continue;
            }
            if (candidates < k) {
                insufficientCandidates++;
            }
            evaluatedUsers++;
            long started = System.nanoTime();
            List<Recommendation> collaborativeResults = trainingData.recommend(userId, parameters);
            long elapsedNanos = System.nanoTime() - started;
            collaborativeNanos += elapsedNanos;
            collaborative.add(collaborativeResults, expected, k);
            started = System.nanoTime();
            List<Recommendation> popularResults = trainingData.popular(userId, k, trainItems);
            elapsedNanos = System.nanoTime() - started;
            popularNanos += elapsedNanos;
            popular.add(popularResults, expected, k);
        }
        return new EvaluationReport(k, cutoff, training.size(), testing.size(), evaluatedUsers,
                coldUsers, insufficientCandidates, collaborative.report("collaborative", available.size(), collaborativeNanos),
                popular.report("popular", available.size(), popularNanos),
                evaluatedUsers == 0 ? "暂无同时具有训练行为和测试行为的用户；新用户冷启动单独覆盖，不计入离线效果" : null);
    }

    private static class MetricAccumulator {
        private double precision;
        private double recall;
        private double hitRate;
        private double ndcg;
        private int users;
        private final Set<Long> recommendedItems = new HashSet<>();

        void add(List<Recommendation> recommendations, Set<Long> expected, int k) {
            int hits = 0;
            double discountedGain = 0D;
            Set<Long> seen = new HashSet<>();
            int rank = 0;
            for (Recommendation recommendation : recommendations) {
                if (rank >= k || !seen.add(recommendation.getResourceId())) {
                    continue;
                }
                rank++;
                recommendedItems.add(recommendation.getResourceId());
                if (expected.contains(recommendation.getResourceId())) {
                    hits++;
                    discountedGain += 1D / (Math.log(rank + 1) / Math.log(2));
                }
            }
            precision += (double) hits / k;
            recall += (double) hits / expected.size();
            hitRate += hits > 0 ? 1D : 0D;
            double idealGain = 0D;
            for (int index = 0; index < Math.min(k, expected.size()); index++) {
                idealGain += 1D / (Math.log(index + 2) / Math.log(2));
            }
            ndcg += idealGain == 0 ? 0D : discountedGain / idealGain;
            users++;
        }

        Map<String, Object> report(String algorithm, int catalogSize, long elapsedNanos) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("algorithm", algorithm);
            result.put("precision", average(precision));
            result.put("recall", average(recall));
            result.put("hitRate", average(hitRate));
            result.put("ndcg", average(ndcg));
            result.put("uniqueRecommendedItems", recommendedItems.size());
            result.put("catalogSize", catalogSize);
            result.put("catalogCoverage", catalogSize == 0 ? 0D : (double) recommendedItems.size() / catalogSize);
            result.put("recommendationTimeMs", elapsedNanos / 1_000_000D);
            result.put("averageRecommendationTimeMsPerUser", users == 0 ? 0D : elapsedNanos / 1_000_000D / users);
            return result;
        }

        private double average(double sum) {
            return users == 0 ? 0D : sum / users;
        }
    }

    public static class EvaluationReport {
        private final int k;
        private final Date cutoff;
        private final int trainingInteractions;
        private final int testInteractions;
        private final int evaluatedUsers;
        private final int coldStartUsers;
        private final int insufficientCandidateUsers;
        private final Map<String, Object> collaborative;
        private final Map<String, Object> popular;
        private final String emptyReason;

        public EvaluationReport(int k, Date cutoff, int trainingInteractions, int testInteractions,
                                int evaluatedUsers, int coldStartUsers, int insufficientCandidateUsers,
                                Map<String, Object> collaborative, Map<String, Object> popular, String emptyReason) {
            this.k = k;
            this.cutoff = cutoff;
            this.trainingInteractions = trainingInteractions;
            this.testInteractions = testInteractions;
            this.evaluatedUsers = evaluatedUsers;
            this.coldStartUsers = coldStartUsers;
            this.insufficientCandidateUsers = insufficientCandidateUsers;
            this.collaborative = collaborative;
            this.popular = popular;
            this.emptyReason = emptyReason;
        }

        static EvaluationReport empty(int k, String reason) {
            return new EvaluationReport(k, null, 0, 0, 0, 0, 0, null, null, reason);
        }

        public Map<String, Object> toMap() {
            Map<String, Object> report = new LinkedHashMap<>();
            report.put("available", evaluatedUsers > 0);
            report.put("k", k);
            report.put("cutoff", cutoff);
            report.put("splitStrategy", "global-time-80-20");
            report.put("trainingInteractions", trainingInteractions);
            report.put("testInteractions", testInteractions);
            report.put("evaluatedUsers", evaluatedUsers);
            report.put("coldStartUsers", coldStartUsers);
            report.put("insufficientCandidateUsers", insufficientCandidateUsers);
            report.put("collaborative", collaborative);
            report.put("popular", popular);
            report.put("emptyReason", emptyReason);
            return report;
        }
    }
}

package com.qing.domain.recommendation;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OfflineEvaluatorTest {

    @Test
    void calculatesAllMetricsFromChronologicalHoldoutForBothModels() {
        List<Interaction> interactions = Arrays.asList(
                interaction(1L, 1L, 1), interaction(2L, 1L, 2),
                interaction(1L, 2L, 3), interaction(2L, 3L, 4),
                interaction(3L, 3L, 5), interaction(1L, 3L, 6),
                interaction(2L, 2L, 7));

        Map<String, Object> report = new OfflineEvaluator().evaluate(interactions,
                Arrays.asList(1L, 2L, 3L), 2, 30D, 1, true).toMap();

        assertTrue((Boolean) report.get("available"));
        assertEquals("global-time-80-20", report.get("splitStrategy"));
        assertEquals(5, report.get("trainingInteractions"));
        assertEquals(2, report.get("testInteractions"));
        assertEquals(2, report.get("evaluatedUsers"));
        assertMetric(report, "collaborative", 0.5D, 1D, 1D, 1D);
        assertMetric(report, "popular", 0.5D, 1D, 1D, 1D);
    }

    @Test
    void returnsEmptyInsteadOfFictitiousMetricsForInsufficientData() {
        Map<String, Object> report = new OfflineEvaluator().evaluate(Collections.emptyList(),
                Arrays.asList(1L, 2L), 10, 30D, 3, true).toMap();
        assertFalse((Boolean) report.get("available"));
        assertEquals(0, report.get("evaluatedUsers"));
        assertEquals(null, report.get("collaborative"));
    }

    @Test
    void reportsColdUsersAndCandidateShortageWithoutPaddingResults() {
        List<Interaction> interactions = Arrays.asList(
                interaction(1L, 1L, 1), interaction(2L, 1L, 2),
                interaction(3L, 2L, 3), interaction(2L, 2L, 4),
                interaction(3L, 1L, 5), interaction(3L, 2L, 6),
                interaction(1L, 2L, 7), interaction(4L, 2L, 8));
        Map<String, Object> report = new OfflineEvaluator().evaluate(interactions,
                Arrays.asList(1L, 2L), 10, 30D, 1, true).toMap();
        assertTrue((Boolean) report.get("available"));
        assertEquals(1, report.get("evaluatedUsers"));
        assertEquals(1, report.get("coldStartUsers"));
        assertEquals(1, report.get("insufficientCandidateUsers"));
        @SuppressWarnings("unchecked")
        Map<String, Object> metric = (Map<String, Object>) report.get("collaborative");
        assertEquals(0.1D, (Double) metric.get("precision"), 0.000001D);
    }

    @Test
    void evaluatesARepeatableLargerDatasetWithCoverageAndRuntimeMetrics() {
        List<Long> catalog = new ArrayList<>();
        for (long resourceId = 1; resourceId <= 240; resourceId++) {
            catalog.add(resourceId);
        }
        List<Interaction> interactions = new ArrayList<>();
        for (long userId = 1; userId <= 120; userId++) {
            int interestGroup = (int) ((userId - 1) % 4);
            int offset = (int) (userId * 7 % 60);
            for (int round = 0; round < 20; round++) {
                long resourceId = interestGroup * 60L + (round + offset) % 60 + 1;
                interactions.add(interaction(userId, resourceId, round));
            }
        }

        Map<String, Object> report = new OfflineEvaluator().evaluate(interactions, catalog,
                10, 30D, 3, true).toMap();

        assertTrue((Boolean) report.get("available"));
        assertEquals(1920, report.get("trainingInteractions"));
        assertEquals(480, report.get("testInteractions"));
        assertEquals(120, report.get("evaluatedUsers"));
        assertScaleMetrics(report, "collaborative");
        assertScaleMetrics(report, "popular");
    }

    private Interaction interaction(Long userId, Long resourceId, int day) {
        return new Interaction(userId, resourceId, new Date(day * 86400000L), 1D);
    }

    private void assertScaleMetrics(Map<String, Object> report, String model) {
        @SuppressWarnings("unchecked")
        Map<String, Object> metric = (Map<String, Object>) report.get(model);
        assertEquals(240, metric.get("catalogSize"));
        assertTrue((Integer) metric.get("uniqueRecommendedItems") > 0);
        assertTrue((Double) metric.get("catalogCoverage") > 0D);
        assertTrue((Double) metric.get("catalogCoverage") <= 1D);
        assertTrue((Double) metric.get("recommendationTimeMs") >= 0D);
        assertTrue((Double) metric.get("averageRecommendationTimeMsPerUser") >= 0D);
    }

    private void assertMetric(Map<String, Object> report, String model, double precision,
                              double recall, double hitRate, double ndcg) {
        @SuppressWarnings("unchecked")
        Map<String, Object> metric = (Map<String, Object>) report.get(model);
        assertEquals(precision, (Double) metric.get("precision"), 0.000001D);
        assertEquals(recall, (Double) metric.get("recall"), 0.000001D);
        assertEquals(hitRate, (Double) metric.get("hitRate"), 0.000001D);
        assertEquals(ndcg, (Double) metric.get("ndcg"), 0.000001D);
    }
}

package com.qing.domain.recommendation;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreferenceDatasetTest {
    private static final Date NOW = new Date(1700000000000L);

    @Test
    void decaysOldBehaviorAndDoesNotRepeatAggregatedItems() {
        Date halfLifeAgo = new Date(NOW.getTime() - 30L * 86400000L);
        List<Interaction> interactions = Arrays.asList(
                new Interaction(1L, 10L, NOW, 1D),
                new Interaction(1L, 10L, NOW, 1D),
                new Interaction(2L, 10L, halfLifeAgo, 1D));
        PreferenceDataset dataset = PreferenceDataset.build(interactions,
                Arrays.asList(10L, 20L), NOW, 30D);

        assertEquals(2D, dataset.vectorOf(1L).get(10L), 0.000001D);
        assertEquals(0.5D, dataset.vectorOf(2L).get(10L), 0.000001D);
        assertEquals(0D, BehaviorWeight.timeDecay(new Date(NOW.getTime() + 1000), NOW, 30D) - 1D);
    }

    @Test
    void returnsPopularFallbackForNewAndNoBehaviorUsers() {
        PreferenceDataset dataset = PreferenceDataset.build(Collections.singletonList(
                new Interaction(1L, 10L, NOW, 1D)), Arrays.asList(10L, 20L), NOW, 30D);

        List<Recommendation> recommendations = dataset.recommend(999L, parameters(2));

        assertEquals(2, recommendations.size());
        assertEquals(10L, recommendations.get(0).getResourceId());
        assertEquals("popular", recommendations.get(0).getType());
    }

    @Test
    void returnsOnlyAvailableCandidatesAndNeverRecommendsSeenItems() {
        PreferenceDataset dataset = PreferenceDataset.build(Arrays.asList(
                new Interaction(1L, 10L, NOW, 1D),
                new Interaction(2L, 10L, NOW, 1D),
                new Interaction(2L, 20L, NOW, 1D)), Arrays.asList(10L, 20L), NOW, 30D);

        List<Recommendation> recommendations = dataset.recommend(1L, parameters(10));

        assertEquals(1, recommendations.size());
        assertEquals(20L, recommendations.get(0).getResourceId());
        assertEquals("collaborative", recommendations.get(0).getType());
    }

    @Test
    void returnsEmptyStateWhenColdStartIsDisabledOrCatalogIsEmpty() {
        PreferenceDataset empty = PreferenceDataset.build(Collections.emptyList(), Collections.emptyList(), NOW, 30D);
        assertTrue(empty.recommend(1L, parameters(10)).isEmpty());

        PreferenceDataset noBehavior = PreferenceDataset.build(Collections.emptyList(),
                Collections.singletonList(1L), NOW, 30D);
        assertTrue(noBehavior.recommend(1L, new RecommendationParameters(10, 3, 30, 30D, false)).isEmpty());
    }

    private RecommendationParameters parameters(int limit) {
        return new RecommendationParameters(limit, 1, 30, 30D, true);
    }
}

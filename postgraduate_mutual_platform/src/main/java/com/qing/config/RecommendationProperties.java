package com.qing.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class RecommendationProperties {
    private final int topK;
    private final int minInteraction;
    private final int halfLifeDays;
    private final int evaluationK;
    private final boolean coldStartEnabled;

    public RecommendationProperties(@Value("${app.recommendation.top-k:20}") int topK,
                                    @Value("${app.recommendation.min-interaction:3}") int minInteraction,
                                    @Value("${app.recommendation.half-life-days:30}") int halfLifeDays,
                                    @Value("${app.recommendation.evaluation-k:10}") int evaluationK,
                                    @Value("${app.recommendation.cold-start-enabled:true}") boolean coldStartEnabled) {
        this.topK = topK;
        this.minInteraction = minInteraction;
        this.halfLifeDays = halfLifeDays;
        this.evaluationK = evaluationK;
        this.coldStartEnabled = coldStartEnabled;
    }

    public int getTopK() {
        return topK;
    }

    public int getMinInteraction() {
        return minInteraction;
    }

    public int getHalfLifeDays() {
        return halfLifeDays;
    }

    public int getEvaluationK() {
        return evaluationK;
    }

    public boolean isColdStartEnabled() {
        return coldStartEnabled;
    }
}

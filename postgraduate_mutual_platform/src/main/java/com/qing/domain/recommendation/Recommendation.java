package com.qing.domain.recommendation;

public class Recommendation {
    private final Long resourceId;
    private final double score;
    private final String type;

    public Recommendation(Long resourceId, double score, String type) {
        this.resourceId = resourceId;
        this.score = score;
        this.type = type;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public double getScore() {
        return score;
    }

    public String getType() {
        return type;
    }
}

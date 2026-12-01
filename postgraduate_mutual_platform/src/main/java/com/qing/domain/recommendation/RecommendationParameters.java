package com.qing.domain.recommendation;

public class RecommendationParameters {
    private final int limit;
    private final int minInteractions;
    private final int neighborCount;
    private final double halfLifeDays;
    private final boolean coldStartEnabled;

    public RecommendationParameters(int limit, int minInteractions, int neighborCount,
                                    double halfLifeDays, boolean coldStartEnabled) {
        if (limit < 1 || minInteractions < 0 || neighborCount < 1 || halfLifeDays <= 0) {
            throw new IllegalArgumentException("Invalid recommendation parameters");
        }
        this.limit = limit;
        this.minInteractions = minInteractions;
        this.neighborCount = neighborCount;
        this.halfLifeDays = halfLifeDays;
        this.coldStartEnabled = coldStartEnabled;
    }

    public int getLimit() {
        return limit;
    }

    public int getMinInteractions() {
        return minInteractions;
    }

    public int getNeighborCount() {
        return neighborCount;
    }

    public double getHalfLifeDays() {
        return halfLifeDays;
    }

    public boolean isColdStartEnabled() {
        return coldStartEnabled;
    }
}

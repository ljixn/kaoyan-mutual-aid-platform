package com.qing.domain.recommendation;

import java.util.Date;

public class Interaction {
    private final Long userId;
    private final Long resourceId;
    private final Date occurredAt;
    private final double weight;

    public Interaction(Long userId, Long resourceId, Date occurredAt, double weight) {
        this.userId = userId;
        this.resourceId = resourceId;
        this.occurredAt = occurredAt;
        this.weight = weight;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getResourceId() {
        return resourceId;
    }

    public Date getOccurredAt() {
        return occurredAt;
    }

    public double getWeight() {
        return weight;
    }
}

package com.qing.domain.recommendation;

import java.util.Date;
import java.util.Locale;

public final class BehaviorWeight {
    private BehaviorWeight() {
    }

    public static double baseWeight(String behaviorType) {
        if (behaviorType == null) {
            return 0.2D;
        }
        switch (behaviorType.toLowerCase(Locale.ROOT)) {
            case "download":
                return 2.0D;
            case "collect":
                return 1.5D;
            case "purchase":
                return 4.0D;
            case "share":
                return 1.0D;
            case "view":
                return 0.5D;
            default:
                return 0.2D;
        }
    }

    public static double timeDecay(Date behaviorTime, Date referenceTime, double halfLifeDays) {
        if (behaviorTime == null || referenceTime == null) {
            return 0D;
        }
        double ageDays = Math.max(0D, referenceTime.getTime() - behaviorTime.getTime()) / 86400000D;
        return Math.pow(0.5D, ageDays / halfLifeDays);
    }
}

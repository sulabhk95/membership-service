package com.firstclub.membership.rule;

import com.firstclub.membership.domain.activity.TierEvaluationContext;

public class MinOrderCountRule implements TierRule {

    private final int minOrderCount;
    private final WindowType windowType;

    public MinOrderCountRule(int minOrderCount, WindowType windowType) {
        if (minOrderCount < 0) throw new IllegalArgumentException("minOrderCount must be non-negative");
        if (windowType == null) throw new IllegalArgumentException("windowType must not be null");
        this.minOrderCount = minOrderCount;
        this.windowType = windowType;
    }

    @Override
    public boolean isSatisfiedBy(TierEvaluationContext snapshot) {
        int orderCount = switch (windowType) {
            case CURRENT_MONTH -> snapshot.orderCountCurrentMonth();
            case ROLLING_30D -> snapshot.orderCountRolling30d();
        };
        return orderCount >= minOrderCount;
    }
}

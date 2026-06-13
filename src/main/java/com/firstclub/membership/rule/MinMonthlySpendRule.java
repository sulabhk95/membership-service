package com.firstclub.membership.rule;

import com.firstclub.membership.domain.activity.TierEvaluationContext;

import java.math.BigDecimal;

public class MinMonthlySpendRule implements TierRule {

    private final BigDecimal minSpend;
    private final WindowType windowType;

    public MinMonthlySpendRule(BigDecimal minSpend, WindowType windowType) {
        if (minSpend == null || minSpend.compareTo(BigDecimal.ZERO) < 0)
            throw new IllegalArgumentException("minSpend must be non-negative");
        if (windowType == null) throw new IllegalArgumentException("windowType must not be null");
        this.minSpend = minSpend;
        this.windowType = windowType;
    }

    public MinMonthlySpendRule(long minSpend, WindowType windowType) {
        this(BigDecimal.valueOf(minSpend), windowType);
    }

    @Override
    public boolean isSatisfiedBy(TierEvaluationContext snapshot) {
        BigDecimal spend = switch (windowType) {
            case CURRENT_MONTH -> snapshot.spendCurrentMonth();
            case ROLLING_30D -> snapshot.spendRolling30d();
        };
        return spend.compareTo(minSpend) >= 0;
    }
}

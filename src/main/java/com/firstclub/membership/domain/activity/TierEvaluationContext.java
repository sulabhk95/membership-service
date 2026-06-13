package com.firstclub.membership.domain.activity;

import com.firstclub.membership.domain.subscription.UserId;

import java.math.BigDecimal;
import java.util.Set;

public record TierEvaluationContext(
        UserId userId,
        int orderCountCurrentMonth,
        int orderCountRolling30d,
        BigDecimal spendCurrentMonth,
        BigDecimal spendRolling30d,
        Set<String> cohorts
) {

    public TierEvaluationContext {
        if (userId == null) throw new IllegalArgumentException("UserId must not be null");
        if (spendCurrentMonth == null) spendCurrentMonth = BigDecimal.ZERO;
        if (spendRolling30d == null) spendRolling30d = BigDecimal.ZERO;
        if (cohorts == null) cohorts = Set.of();
    }
}

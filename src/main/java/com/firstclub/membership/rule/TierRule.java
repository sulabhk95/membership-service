package com.firstclub.membership.rule;

import com.firstclub.membership.domain.activity.TierEvaluationContext;

public interface TierRule {

    boolean isSatisfiedBy(TierEvaluationContext snapshot);

    default TierRule and(TierRule other) {
        return snapshot -> this.isSatisfiedBy(snapshot) && other.isSatisfiedBy(snapshot);
    }

    default TierRule or(TierRule other) {
        return snapshot -> this.isSatisfiedBy(snapshot) || other.isSatisfiedBy(snapshot);
    }

    default TierRule not() {
        return snapshot -> !this.isSatisfiedBy(snapshot);
    }
}

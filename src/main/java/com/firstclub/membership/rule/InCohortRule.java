package com.firstclub.membership.rule;

import com.firstclub.membership.domain.activity.TierEvaluationContext;

import java.util.Collections;
import java.util.Set;

public class InCohortRule implements TierRule {

    private final Set<String> targetCohorts;

    public InCohortRule(Set<String> targetCohorts) {
        if (targetCohorts == null || targetCohorts.isEmpty())
            throw new IllegalArgumentException("targetCohorts must not be null or empty");
        this.targetCohorts = Set.copyOf(targetCohorts);
    }

    public InCohortRule(String... cohorts) {
        this(Set.of(cohorts));
    }

    @Override
    public boolean isSatisfiedBy(TierEvaluationContext snapshot) {
        return !Collections.disjoint(snapshot.cohorts(), targetCohorts);
    }
}

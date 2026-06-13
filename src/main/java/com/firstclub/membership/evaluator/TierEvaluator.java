package com.firstclub.membership.evaluator;

import com.firstclub.membership.domain.activity.TierEvaluationContext;
import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierLevel;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class TierEvaluator {

    public TierLevel evaluate(TierEvaluationContext snapshot, List<MembershipTier> tiersDescending) {
        for (MembershipTier tier : tiersDescending) {
            if (tier.getEligibilityRule() != null && tier.getEligibilityRule().isSatisfiedBy(snapshot)) {
                return tier.getLevel();
            }
        }

        return TierLevel.NONE;
    }
}

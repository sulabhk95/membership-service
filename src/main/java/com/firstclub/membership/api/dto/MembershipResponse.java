package com.firstclub.membership.api.dto;

import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.service.MembershipQueryService.MembershipView;

import java.time.Instant;

public record MembershipResponse(
        String userId,
        TierLevel paidTier,
        TierLevel earnedTier,
        TierLevel effectiveTier,
        SubscriptionInfo activeSubscription
) {

    public record SubscriptionInfo(
            String subscriptionId,
            String planId,
            String tierId,
            Instant expiresAt
    ) {}

    public static MembershipResponse from(MembershipView view) {
        SubscriptionInfo subInfo = null;
        if (view.activeSubscription() != null) {
            subInfo = new SubscriptionInfo(
                    view.activeSubscription().getId().value(),
                    view.activeSubscription().getPlanId().value(),
                    view.activeSubscription().getTierId().value(),
                    view.activeSubscription().getExpiresAt()
            );
        }

        return new MembershipResponse(
                view.userId().value(),
                view.paidTier(),
                view.earnedTier(),
                view.effectiveTier(),
                subInfo
        );
    }
}

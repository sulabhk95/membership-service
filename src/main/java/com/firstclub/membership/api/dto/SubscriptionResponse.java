package com.firstclub.membership.api.dto;

import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.SubscriptionStatus;

import java.time.Instant;

public record SubscriptionResponse(
        String id,
        String userId,
        String planId,
        String tierId,
        String pendingTierId,
        SubscriptionStatus status,
        boolean active,
        Instant createdAt,
        Instant expiresAt,
        Instant updatedAt
) {

    public static SubscriptionResponse from(Subscription subscription) {
        return new SubscriptionResponse(
                subscription.getId().value(),
                subscription.getUserId().value(),
                subscription.getPlanId().value(),
                subscription.getTierId().value(),
                subscription.getPendingTierId() != null ? subscription.getPendingTierId().value() : null,
                subscription.getStatus(),
                subscription.isActive(),
                subscription.getCreatedAt(),
                subscription.getExpiresAt(),
                subscription.getUpdatedAt()
        );
    }
}

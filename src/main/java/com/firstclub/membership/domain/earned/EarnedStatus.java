package com.firstclub.membership.domain.earned;

import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.TierLevel;

import java.time.Instant;

public record EarnedStatus(
        UserId userId,
        TierLevel earnedTier,
        Instant earnedAt,
        Instant expiresAt
) {

    public EarnedStatus {
        if (userId == null) {
            throw new IllegalArgumentException("UserId must not be null");
        }
        if (earnedTier == null) {
            throw new IllegalArgumentException("EarnedTier must not be null");
        }
        if (earnedAt == null) {
            throw new IllegalArgumentException("EarnedAt must not be null");
        }
    }

    public boolean isActive() {
        return expiresAt == null || expiresAt.isAfter(Instant.now());
    }

    public static EarnedStatus of(UserId userId, TierLevel earnedTier) {
        return new EarnedStatus(userId, earnedTier, Instant.now(), null);
    }

    public static EarnedStatus of(UserId userId, TierLevel earnedTier, Instant expiresAt) {
        return new EarnedStatus(userId, earnedTier, Instant.now(), expiresAt);
    }
}

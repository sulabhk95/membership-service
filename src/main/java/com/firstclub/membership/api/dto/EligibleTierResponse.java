package com.firstclub.membership.api.dto;

import com.firstclub.membership.domain.tier.TierLevel;

public record EligibleTierResponse(
        String userId,
        TierLevel eligibleTier
) {}

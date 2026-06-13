package com.firstclub.membership.api.dto;

import com.firstclub.membership.domain.tier.TierLevel;

public record ReevaluateResponse(
        String userId,
        TierLevel newEarnedTier
) {}

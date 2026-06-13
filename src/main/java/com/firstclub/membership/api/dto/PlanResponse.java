package com.firstclub.membership.api.dto;

import com.firstclub.membership.domain.plan.MembershipPlan;
import com.firstclub.membership.domain.plan.PlanType;

import java.math.BigDecimal;
import java.time.Duration;

public record PlanResponse(
        String id,
        PlanType type,
        String name,
        BigDecimal priceAmount,
        String priceCurrency,
        long durationDays,
        boolean active
) {

    public static PlanResponse from(MembershipPlan plan) {
        return new PlanResponse(
                plan.getId().value(),
                plan.getType(),
                plan.getName(),
                plan.getPrice().amount(),
                plan.getPrice().currency().getCurrencyCode(),
                plan.getDuration().toDays(),
                plan.isActive()
        );
    }
}

package com.firstclub.membership.domain.plan;

import java.util.UUID;

public record PlanId(String value) {

    public PlanId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("PlanId value must not be blank");
        }
    }

    public static PlanId of(String value) {
        return new PlanId(value);
    }

    public static PlanId generate() {
        return new PlanId(UUID.randomUUID().toString());
    }

    @Override
    public String toString() {
        return value;
    }
}

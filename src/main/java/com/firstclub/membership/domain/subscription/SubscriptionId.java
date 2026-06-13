package com.firstclub.membership.domain.subscription;

import java.util.UUID;

public record SubscriptionId(String value) {

    public SubscriptionId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("SubscriptionId value must not be blank");
        }
    }

    public static SubscriptionId generate() {
        return new SubscriptionId(UUID.randomUUID().toString());
    }

    public static SubscriptionId of(String value) {
        return new SubscriptionId(value);
    }

    @Override
    public String toString() {
        return value;
    }
}

package com.firstclub.membership.domain.tier;

import java.util.UUID;

public record TierId(String value) {

    public TierId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("TierId value must not be blank");
        }
    }

    public static TierId of(String value) {
        return new TierId(value);
    }

    public static TierId generate() {
        return new TierId(UUID.randomUUID().toString());
    }

    @Override
    public String toString() {
        return value;
    }
}

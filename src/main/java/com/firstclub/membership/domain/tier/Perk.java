package com.firstclub.membership.domain.tier;

import java.util.Map;

public record Perk(PerkType type, String description, Map<String, Object> attributes) {

    public Perk {
        if (type == null) throw new IllegalArgumentException("Perk type must not be null");
        if (description == null || description.isBlank()) throw new IllegalArgumentException("Perk description must not be blank");
        attributes = attributes != null ? Map.copyOf(attributes) : Map.of();
    }

    public static Perk of(PerkType type, String description) {
        return new Perk(type, description, Map.of());
    }

    public static Perk of(PerkType type, String description, Map<String, Object> attributes) {
        return new Perk(type, description, attributes);
    }
}

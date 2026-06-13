package com.firstclub.membership.domain.plan;

import java.time.Duration;

public class MembershipPlan {

    private final PlanId id;
    private final PlanType type;
    private final String name;
    private final Money price;
    private final Duration duration;
    private boolean active;

    public MembershipPlan(PlanId id, PlanType type, String name, Money price, Duration duration) {
        this.id = id;
        this.type = type;
        this.name = name;
        this.price = price;
        this.duration = duration;
        this.active = true;
    }

    public PlanId getId() {
        return id;
    }

    public PlanType getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public Money getPrice() {
        return price;
    }

    public Duration getDuration() {
        return duration;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return "MembershipPlan{id=" + id + ", type=" + type + ", name='" + name + "', price=" + price + "}";
    }
}

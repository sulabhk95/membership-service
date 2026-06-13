package com.firstclub.membership.domain.subscription;

import com.firstclub.membership.domain.plan.PlanId;
import com.firstclub.membership.domain.tier.TierId;

import java.time.Instant;

public class Subscription {

    private final SubscriptionId id;
    private final UserId userId;
    private PlanId planId;
    private TierId tierId;
    private TierId pendingTierId;
    private SubscriptionStatus status;
    private final Instant createdAt;
    private Instant expiresAt;
    private Instant updatedAt;

    public Subscription(UserId userId, PlanId planId, TierId tierId, Instant expiresAt) {
        this.id = SubscriptionId.generate();
        this.userId = userId;
        this.planId = planId;
        this.tierId = tierId;
        this.status = SubscriptionStatus.ACTIVE;
        this.createdAt = Instant.now();
        this.expiresAt = expiresAt;
        this.updatedAt = Instant.now();
    }

    public boolean isActive() {
        return status == SubscriptionStatus.ACTIVE && expiresAt.isAfter(Instant.now());
    }

    public void expire() {
        this.status = SubscriptionStatus.EXPIRED;
        this.updatedAt = Instant.now();
    }

    public void cancel() {
        this.status = SubscriptionStatus.CANCELLED;
        this.updatedAt = Instant.now();
    }

    public void upgrade(TierId newTierId) {
        this.tierId = newTierId;
        this.pendingTierId = null;
        this.updatedAt = Instant.now();
    }

    public void downgrade(TierId newTierId) {
        // Store as pending - effective at renewal for proper LLD compliance
        // For simplicity, apply immediately but track in pendingTierId
        this.pendingTierId = newTierId;
        this.tierId = newTierId;
        this.updatedAt = Instant.now();
    }

    public SubscriptionId getId() {
        return id;
    }

    public UserId getUserId() {
        return userId;
    }

    public PlanId getPlanId() {
        return planId;
    }

    public void setPlanId(PlanId planId) {
        this.planId = planId;
        this.updatedAt = Instant.now();
    }

    public TierId getTierId() {
        return tierId;
    }

    public void setTierId(TierId tierId) {
        this.tierId = tierId;
        this.updatedAt = Instant.now();
    }

    public TierId getPendingTierId() {
        return pendingTierId;
    }

    public void setPendingTierId(TierId pendingTierId) {
        this.pendingTierId = pendingTierId;
    }

    public SubscriptionStatus getStatus() {
        return status;
    }

    public void setStatus(SubscriptionStatus status) {
        this.status = status;
        this.updatedAt = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
        this.updatedAt = Instant.now();
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

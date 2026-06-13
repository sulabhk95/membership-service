package com.firstclub.membership.repository;

import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.SubscriptionId;
import com.firstclub.membership.domain.subscription.SubscriptionStatus;
import com.firstclub.membership.domain.subscription.UserId;

import java.util.List;
import java.util.Optional;

public interface SubscriptionRepository {

    /**
     * Save a subscription without version check.
     */
    Subscription save(Subscription subscription);

    /**
     * Save a subscription with optimistic locking.
     * Throws OptimisticLockException if the stored version doesn't match expectedVersion.
     */
    Subscription save(Subscription subscription, long expectedVersion);

    Optional<Subscription> findById(SubscriptionId subscriptionId);

    List<Subscription> findByUserId(UserId userId);

    Optional<Subscription> findActiveByUserId(UserId userId);

    List<Subscription> findByStatus(SubscriptionStatus status);

    void deleteById(SubscriptionId subscriptionId);
}

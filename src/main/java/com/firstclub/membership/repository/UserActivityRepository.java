package com.firstclub.membership.repository;

import com.firstclub.membership.domain.activity.UserActivity;
import com.firstclub.membership.domain.subscription.UserId;

import java.util.Optional;

public interface UserActivityRepository {

    /**
     * Save user activity without version check.
     */
    UserActivity save(UserActivity userActivity);

    /**
     * Save user activity with optimistic locking.
     * Throws OptimisticLockException if the stored version doesn't match expectedVersion.
     */
    UserActivity save(UserActivity userActivity, long expectedVersion);

    Optional<UserActivity> findByUserId(UserId userId);

    void deleteByUserId(UserId userId);
}

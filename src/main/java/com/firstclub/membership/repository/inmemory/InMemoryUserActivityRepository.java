package com.firstclub.membership.repository.inmemory;

import com.firstclub.membership.domain.activity.UserActivity;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.exception.OptimisticLockException;
import com.firstclub.membership.repository.UserActivityRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryUserActivityRepository implements UserActivityRepository {

    private final ConcurrentHashMap<String, UserActivity> store = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> versions = new ConcurrentHashMap<>();

    @Override
    public UserActivity save(UserActivity userActivity) {
        String key = userActivity.getUserId().value();
        store.put(key, userActivity);
        versions.merge(key, 1L, Long::sum);
        return userActivity;
    }

    @Override
    public UserActivity save(UserActivity userActivity, long expectedVersion) {
        String key = userActivity.getUserId().value();
        long[] result = new long[]{-1};

        versions.compute(key, (k, currentVersion) -> {
            long current = currentVersion == null ? 0L : currentVersion;
            if (current != expectedVersion) {
                result[0] = current;
                return currentVersion; // no change
            }
            result[0] = -1; // signal success
            userActivity.setVersion(current + 1);
            return current + 1;
        });

        if (result[0] != -1) {
            throw new OptimisticLockException("UserActivity", key, expectedVersion, result[0]);
        }

        store.put(key, userActivity);
        return userActivity;
    }

    @Override
    public Optional<UserActivity> findByUserId(UserId userId) {
        return Optional.ofNullable(store.get(userId.value()));
    }

    @Override
    public void deleteByUserId(UserId userId) {
        String key = userId.value();
        store.remove(key);
        versions.remove(key);
    }
}

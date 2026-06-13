package com.firstclub.membership.repository.inmemory;

import com.firstclub.membership.domain.subscription.Subscription;
import com.firstclub.membership.domain.subscription.SubscriptionId;
import com.firstclub.membership.domain.subscription.SubscriptionStatus;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.exception.OptimisticLockException;
import com.firstclub.membership.repository.SubscriptionRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class InMemorySubscriptionRepository implements SubscriptionRepository {

    private final ConcurrentHashMap<String, Subscription> store = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> versions = new ConcurrentHashMap<>();

    @Override
    public Subscription save(Subscription subscription) {
        String key = subscription.getId().value();
        store.put(key, subscription);
        versions.merge(key, 1L, Long::sum);
        return subscription;
    }

    @Override
    public Subscription save(Subscription subscription, long expectedVersion) {
        String key = subscription.getId().value();
        long[] result = new long[]{-1};

        versions.compute(key, (k, currentVersion) -> {
            long current = currentVersion == null ? 0L : currentVersion;
            if (current != expectedVersion) {
                result[0] = current;
                return currentVersion; // no change
            }
            result[0] = -1; // signal success
            return current + 1;
        });

        if (result[0] != -1) {
            throw new OptimisticLockException("Subscription", key, expectedVersion, result[0]);
        }

        store.put(key, subscription);
        return subscription;
    }

    @Override
    public Optional<Subscription> findById(SubscriptionId subscriptionId) {
        return Optional.ofNullable(store.get(subscriptionId.value()));
    }

    @Override
    public List<Subscription> findByUserId(UserId userId) {
        return store.values().stream()
                .filter(s -> s.getUserId().equals(userId))
                .toList();
    }

    @Override
    public Optional<Subscription> findActiveByUserId(UserId userId) {
        return store.values().stream()
                .filter(s -> s.getUserId().equals(userId) && s.isActive())
                .findFirst();
    }

    @Override
    public List<Subscription> findByStatus(SubscriptionStatus status) {
        return store.values().stream()
                .filter(s -> s.getStatus() == status)
                .toList();
    }

    @Override
    public void deleteById(SubscriptionId subscriptionId) {
        String key = subscriptionId.value();
        store.remove(key);
        versions.remove(key);
    }
}

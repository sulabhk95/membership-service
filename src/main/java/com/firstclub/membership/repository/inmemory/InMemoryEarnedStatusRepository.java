package com.firstclub.membership.repository.inmemory;

import com.firstclub.membership.domain.earned.EarnedStatus;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.repository.EarnedStatusRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryEarnedStatusRepository implements EarnedStatusRepository {

    private final ConcurrentHashMap<String, EarnedStatus> store = new ConcurrentHashMap<>();

    @Override
    public EarnedStatus save(EarnedStatus earnedStatus) {
        store.put(earnedStatus.userId().value(), earnedStatus);
        return earnedStatus;
    }

    @Override
    public Optional<EarnedStatus> findByUserId(UserId userId) {
        return Optional.ofNullable(store.get(userId.value()));
    }

    @Override
    public void deleteByUserId(UserId userId) {
        store.remove(userId.value());
    }
}

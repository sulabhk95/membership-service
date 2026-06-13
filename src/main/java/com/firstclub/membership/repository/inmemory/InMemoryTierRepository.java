package com.firstclub.membership.repository.inmemory;

import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.repository.TierRepository;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTierRepository implements TierRepository {

    private final ConcurrentHashMap<String, MembershipTier> store = new ConcurrentHashMap<>();

    @Override
    public MembershipTier save(MembershipTier tier) {
        store.put(tier.getId().value(), tier);
        return tier;
    }

    @Override
    public Optional<MembershipTier> findById(TierId tierId) {
        return Optional.ofNullable(store.get(tierId.value()));
    }

    @Override
    public Optional<MembershipTier> findByLevel(TierLevel level) {
        return store.values().stream()
                .filter(t -> t.getLevel() == level)
                .findFirst();
    }

    @Override
    public List<MembershipTier> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public List<MembershipTier> findAllOrderedByRank() {
        return store.values().stream()
                .sorted(Comparator.comparingInt(MembershipTier::getRank))
                .toList();
    }

    @Override
    public void deleteById(TierId tierId) {
        store.remove(tierId.value());
    }
}

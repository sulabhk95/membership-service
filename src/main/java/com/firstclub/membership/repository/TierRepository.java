package com.firstclub.membership.repository;

import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.domain.tier.TierLevel;

import java.util.List;
import java.util.Optional;

public interface TierRepository {

    MembershipTier save(MembershipTier tier);

    Optional<MembershipTier> findById(TierId tierId);

    Optional<MembershipTier> findByLevel(TierLevel level);

    List<MembershipTier> findAll();

    List<MembershipTier> findAllOrderedByRank();

    void deleteById(TierId tierId);
}

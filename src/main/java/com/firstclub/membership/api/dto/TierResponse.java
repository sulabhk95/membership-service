package com.firstclub.membership.api.dto;

import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.Perk;
import com.firstclub.membership.domain.tier.PerkType;
import com.firstclub.membership.domain.tier.TierLevel;

import java.util.List;

public record TierResponse(
        String id,
        TierLevel level,
        String name,
        int rank,
        List<PerkInfo> perks
) {

    public record PerkInfo(PerkType type, String description, java.util.Map<String, Object> attributes) {
        public static PerkInfo from(Perk perk) {
            return new PerkInfo(perk.type(), perk.description(), perk.attributes());
        }
    }

    public static TierResponse from(MembershipTier tier) {
        return new TierResponse(
                tier.getId().value(),
                tier.getLevel(),
                tier.getName(),
                tier.getRank(),
                tier.getPerks().stream().map(PerkInfo::from).toList()
        );
    }
}

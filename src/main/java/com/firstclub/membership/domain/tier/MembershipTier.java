package com.firstclub.membership.domain.tier;

import com.firstclub.membership.rule.TierRule;

import java.util.ArrayList;
import java.util.List;

public class MembershipTier {

    private final TierId id;
    private final TierLevel level;
    private final String name;
    private final List<Perk> perks;
    private TierRule eligibilityRule;
    private boolean enforceEligibilityForPurchase;

    public MembershipTier(TierId id, TierLevel level, String name, List<Perk> perks,
                          TierRule eligibilityRule, boolean enforceEligibilityForPurchase) {
        this.id = id;
        this.level = level;
        this.name = name;
        this.perks = new ArrayList<>(perks);
        this.eligibilityRule = eligibilityRule;
        this.enforceEligibilityForPurchase = enforceEligibilityForPurchase;
    }

    public TierId getId() {
        return id;
    }

    public TierLevel getLevel() {
        return level;
    }

    public int getRank() {
        return level.rank();
    }

    public String getName() {
        return name;
    }

    public List<Perk> getPerks() {
        return List.copyOf(perks);
    }

    public TierRule getEligibilityRule() {
        return eligibilityRule;
    }

    public void setEligibilityRule(TierRule eligibilityRule) {
        this.eligibilityRule = eligibilityRule;
    }

    public boolean isEnforceEligibilityForPurchase() {
        return enforceEligibilityForPurchase;
    }

    public void setEnforceEligibilityForPurchase(boolean enforceEligibilityForPurchase) {
        this.enforceEligibilityForPurchase = enforceEligibilityForPurchase;
    }

    @Override
    public String toString() {
        return "MembershipTier{id=" + id + ", level=" + level + ", name='" + name + "'}";
    }
}

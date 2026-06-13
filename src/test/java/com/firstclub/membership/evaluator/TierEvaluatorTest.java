package com.firstclub.membership.evaluator;

import com.firstclub.membership.domain.activity.TierEvaluationContext;
import com.firstclub.membership.domain.subscription.UserId;
import com.firstclub.membership.domain.tier.MembershipTier;
import com.firstclub.membership.domain.tier.TierId;
import com.firstclub.membership.domain.tier.TierLevel;
import com.firstclub.membership.rule.TierRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TierEvaluatorTest {

    private final TierEvaluator evaluator = new TierEvaluator();

    @Test
    void returns_highest_qualifying_tier() {
        // PLATINUM fails, GOLD passes, SILVER passes — should return GOLD
        List<MembershipTier> tiers = List.of(
                tier(TierLevel.PLATINUM, alwaysFalse()),
                tier(TierLevel.GOLD,     alwaysTrue()),
                tier(TierLevel.SILVER,   alwaysTrue())
        );

        assertEquals(TierLevel.GOLD, evaluator.evaluate(emptySnapshot(), tiers));
    }

    @Test
    void returns_none_when_no_tier_qualifies() {
        List<MembershipTier> tiers = List.of(
                tier(TierLevel.PLATINUM, alwaysFalse()),
                tier(TierLevel.GOLD,     alwaysFalse()),
                tier(TierLevel.SILVER,   alwaysFalse())
        );

        assertEquals(TierLevel.NONE, evaluator.evaluate(emptySnapshot(), tiers));
    }

    @Test
    void returns_none_for_empty_tier_list() {
        assertEquals(TierLevel.NONE, evaluator.evaluate(emptySnapshot(), List.of()));
    }

    @Test
    void returns_platinum_when_all_qualify() {
        List<MembershipTier> tiers = List.of(
                tier(TierLevel.PLATINUM, alwaysTrue()),
                tier(TierLevel.GOLD,     alwaysTrue()),
                tier(TierLevel.SILVER,   alwaysTrue())
        );

        assertEquals(TierLevel.PLATINUM, evaluator.evaluate(emptySnapshot(), tiers));
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static MembershipTier tier(TierLevel level, TierRule rule) {
        return new MembershipTier(TierId.of(level.name().toLowerCase()),
                level, level.name(), List.of(), rule, false);
    }

    private static TierRule alwaysTrue()  { return snapshot -> true; }
    private static TierRule alwaysFalse() { return snapshot -> false; }

    private static TierEvaluationContext emptySnapshot() {
        return new TierEvaluationContext(UserId.of("u1"), 0, 0,
                BigDecimal.ZERO, BigDecimal.ZERO, Set.of());
    }
}

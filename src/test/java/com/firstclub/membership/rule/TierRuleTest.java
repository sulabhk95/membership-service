package com.firstclub.membership.rule;

import com.firstclub.membership.domain.activity.TierEvaluationContext;
import com.firstclub.membership.domain.subscription.UserId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TierRuleTest {

    // ── MinOrderCountRule ─────────────────────────────────────────────────────

    @Test
    void orderCount_passes_when_threshold_met() {
        TierRule rule = new MinOrderCountRule(3, WindowType.CURRENT_MONTH);
        assertTrue(rule.isSatisfiedBy(snapshot(3, 0, 0, 0)));
    }

    @Test
    void orderCount_fails_when_below_threshold() {
        TierRule rule = new MinOrderCountRule(3, WindowType.CURRENT_MONTH);
        assertFalse(rule.isSatisfiedBy(snapshot(2, 0, 0, 0)));
    }

    @Test
    void orderCount_rolling_uses_rolling_field() {
        TierRule rule = new MinOrderCountRule(5, WindowType.ROLLING_30D);
        assertFalse(rule.isSatisfiedBy(snapshot(3, 4, 0, 0))); // rolling = 4, not enough
        assertTrue(rule.isSatisfiedBy(snapshot(3, 5, 0, 0)));  // rolling = 5, passes
    }

    // ── MinMonthlySpendRule ───────────────────────────────────────────────────

    @Test
    void spend_passes_when_threshold_met() {
        TierRule rule = new MinMonthlySpendRule(5000L, WindowType.CURRENT_MONTH);
        assertTrue(rule.isSatisfiedBy(snapshot(0, 0, 5000, 0)));
    }

    @Test
    void spend_fails_when_below_threshold() {
        TierRule rule = new MinMonthlySpendRule(5000L, WindowType.CURRENT_MONTH);
        assertFalse(rule.isSatisfiedBy(snapshot(0, 0, 4999, 0)));
    }

    @Test
    void spend_rolling_uses_rolling_field() {
        TierRule rule = new MinMonthlySpendRule(5000L, WindowType.ROLLING_30D);
        assertFalse(rule.isSatisfiedBy(snapshot(0, 0, 6000, 4999))); // rolling = 4999
        assertTrue(rule.isSatisfiedBy(snapshot(0, 0, 1000, 5000)));  // rolling = 5000
    }

    // ── InCohortRule ──────────────────────────────────────────────────────────

    @Test
    void cohort_passes_when_user_is_member() {
        TierRule rule = new InCohortRule("VIP", "INFLUENCER");
        assertTrue(rule.isSatisfiedBy(snapshotWithCohorts("VIP")));
    }

    @Test
    void cohort_fails_when_user_is_not_a_member() {
        TierRule rule = new InCohortRule("VIP", "INFLUENCER");
        assertFalse(rule.isSatisfiedBy(snapshotWithCohorts("REGULAR")));
    }

    @Test
    void cohort_passes_on_any_matching_cohort() {
        TierRule rule = new InCohortRule("VIP", "INFLUENCER");
        assertTrue(rule.isSatisfiedBy(snapshotWithCohorts("REGULAR", "INFLUENCER")));
    }

    // ── Combinators ───────────────────────────────────────────────────────────

    @Test
    void and_passes_only_when_both_pass() {
        TierRule both = new MinOrderCountRule(2, WindowType.CURRENT_MONTH)
                .and(new MinMonthlySpendRule(1000L, WindowType.CURRENT_MONTH));

        assertFalse(both.isSatisfiedBy(snapshot(2, 0, 500, 0)));  // spend fails
        assertFalse(both.isSatisfiedBy(snapshot(1, 0, 1000, 0))); // orders fail
        assertTrue(both.isSatisfiedBy(snapshot(2, 0, 1000, 0)));  // both pass
    }

    @Test
    void or_passes_when_either_passes() {
        TierRule either = new MinMonthlySpendRule(50000L, WindowType.CURRENT_MONTH)
                .or(new InCohortRule("VIP"));

        assertTrue(either.isSatisfiedBy(snapshot(0, 0, 50000, 0)));       // spend passes
        assertTrue(either.isSatisfiedBy(snapshotWithCohorts("VIP")));     // cohort passes
        assertFalse(either.isSatisfiedBy(snapshot(0, 0, 1000, 0)));       // neither passes
    }

    @Test
    void not_inverts_the_result() {
        TierRule rule = new MinOrderCountRule(5, WindowType.CURRENT_MONTH).not();
        assertTrue(rule.isSatisfiedBy(snapshot(4, 0, 0, 0)));  // 4 < 5, rule fails → not = true
        assertFalse(rule.isSatisfiedBy(snapshot(5, 0, 0, 0))); // 5 >= 5, rule passes → not = false
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static TierEvaluationContext snapshot(int ordersMonth, int ordersRolling,
                                                   long spendMonth, long spendRolling) {
        return new TierEvaluationContext(UserId.of("u1"),
                ordersMonth, ordersRolling,
                BigDecimal.valueOf(spendMonth), BigDecimal.valueOf(spendRolling),
                Set.of());
    }

    private static TierEvaluationContext snapshotWithCohorts(String... cohorts) {
        return new TierEvaluationContext(UserId.of("u1"), 0, 0,
                BigDecimal.ZERO, BigDecimal.ZERO, Set.of(cohorts));
    }
}

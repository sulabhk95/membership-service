package com.firstclub.membership.domain;

import com.firstclub.membership.domain.activity.ActivityEvent;
import com.firstclub.membership.domain.activity.ActivityEventType;
import com.firstclub.membership.domain.activity.EventId;
import com.firstclub.membership.domain.activity.TierEvaluationContext;
import com.firstclub.membership.domain.activity.UserActivity;
import com.firstclub.membership.domain.subscription.UserId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserActivityTest {

    private static final UserId USER = UserId.of("user-1");

    @Test
    void order_placed_increments_count_and_spend() {
        UserActivity activity = UserActivity.empty(USER);
        activity.apply(orderPlaced(Instant.now(), 3000));

        TierEvaluationContext ctx = activity.toEvaluationContext();
        assertEquals(1, ctx.orderCountCurrentMonth());
        assertEquals(BigDecimal.valueOf(3000), ctx.spendCurrentMonth());
    }

    @Test
    void multiple_orders_accumulate() {
        UserActivity activity = UserActivity.empty(USER);
        activity.apply(orderPlaced(Instant.now(), 2000));
        activity.apply(orderPlaced(Instant.now(), 3000));

        TierEvaluationContext ctx = activity.toEvaluationContext();
        assertEquals(2, ctx.orderCountCurrentMonth());
        assertEquals(BigDecimal.valueOf(5000), ctx.spendCurrentMonth());
    }

    @Test
    void order_cancelled_decrements_count_and_spend() {
        UserActivity activity = UserActivity.empty(USER);
        activity.apply(orderPlaced(Instant.now(), 5000));
        activity.apply(orderCancelled(Instant.now(), 5000));

        TierEvaluationContext ctx = activity.toEvaluationContext();
        assertEquals(0, ctx.orderCountCurrentMonth());
        assertEquals(BigDecimal.valueOf(0), ctx.spendCurrentMonth());
    }

    @Test
    void cohort_assigned_adds_cohorts_to_context() {
        UserActivity activity = UserActivity.empty(USER);
        activity.apply(cohortAssigned(Instant.now(), "VIP", "INFLUENCER"));

        TierEvaluationContext ctx = activity.toEvaluationContext();
        assertTrue(ctx.cohorts().contains("VIP"));
        assertTrue(ctx.cohorts().contains("INFLUENCER"));
    }

    @Test
    void previous_month_orders_appear_in_rolling_but_not_current() {
        UserActivity activity = UserActivity.empty(USER);
        Instant lastMonth = ZonedDateTime.now(ZoneOffset.UTC).minusMonths(1).toInstant();

        activity.apply(orderPlaced(lastMonth, 4000));
        activity.apply(orderPlaced(Instant.now(), 1000));

        TierEvaluationContext ctx = activity.toEvaluationContext();
        assertEquals(1, ctx.orderCountCurrentMonth());
        assertEquals(2, ctx.orderCountRolling30d());
        assertEquals(BigDecimal.valueOf(1000), ctx.spendCurrentMonth());
        assertEquals(BigDecimal.valueOf(5000), ctx.spendRolling30d());
    }

    @Test
    void fresh_activity_has_no_orders_or_spend() {
        TierEvaluationContext ctx = UserActivity.empty(USER).toEvaluationContext();
        assertEquals(0, ctx.orderCountCurrentMonth());
        assertEquals(BigDecimal.ZERO, ctx.spendCurrentMonth());
        assertTrue(ctx.cohorts().isEmpty());
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private static ActivityEvent orderPlaced(Instant occurredAt, long amount) {
        return new ActivityEvent(EventId.generate(), USER, ActivityEventType.ORDER_PLACED,
                occurredAt, BigDecimal.valueOf(amount), Set.of());
    }

    private static ActivityEvent orderCancelled(Instant occurredAt, long amount) {
        return new ActivityEvent(EventId.generate(), USER, ActivityEventType.ORDER_CANCELLED,
                occurredAt, BigDecimal.valueOf(amount), Set.of());
    }

    private static ActivityEvent cohortAssigned(Instant occurredAt, String... cohorts) {
        return new ActivityEvent(EventId.generate(), USER, ActivityEventType.COHORT_ASSIGNED,
                occurredAt, null, Set.of(cohorts));
    }
}

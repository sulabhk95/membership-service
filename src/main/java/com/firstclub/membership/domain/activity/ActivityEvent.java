package com.firstclub.membership.domain.activity;

import com.firstclub.membership.domain.subscription.UserId;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Set;

public record ActivityEvent(
        EventId eventId,
        UserId userId,
        ActivityEventType type,
        Instant occurredAt,
        BigDecimal amount,
        Set<String> cohorts,
        YearMonth period
) {

    public ActivityEvent(EventId eventId, UserId userId, ActivityEventType type,
                         Instant occurredAt, BigDecimal amount, Set<String> cohorts) {
        this(
                eventId,
                userId,
                type,
                occurredAt,
                amount,
                cohorts,
                YearMonth.from(occurredAt.atZone(ZoneOffset.UTC))
        );
    }

    public static ActivityEvent orderPlaced(UserId userId, BigDecimal amount, Instant occurredAt) {
        return new ActivityEvent(EventId.generate(), userId, ActivityEventType.ORDER_PLACED,
                occurredAt, amount, Set.of());
    }

    public static ActivityEvent orderCancelled(UserId userId, BigDecimal amount, Instant occurredAt) {
        return new ActivityEvent(EventId.generate(), userId, ActivityEventType.ORDER_CANCELLED,
                occurredAt, amount, Set.of());
    }

    public static ActivityEvent cohortAssigned(UserId userId, Set<String> cohorts, Instant occurredAt) {
        return new ActivityEvent(EventId.generate(), userId, ActivityEventType.COHORT_ASSIGNED,
                occurredAt, BigDecimal.ZERO, cohorts);
    }
}

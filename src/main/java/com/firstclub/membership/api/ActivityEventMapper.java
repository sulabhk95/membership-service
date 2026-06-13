package com.firstclub.membership.api;

import com.firstclub.membership.api.dto.ActivityEventRequest;
import com.firstclub.membership.api.dto.CohortAssignedRequest;
import com.firstclub.membership.api.dto.OrderCancelledRequest;
import com.firstclub.membership.api.dto.OrderPlacedRequest;
import com.firstclub.membership.domain.activity.ActivityEvent;
import com.firstclub.membership.domain.activity.ActivityEventType;
import com.firstclub.membership.domain.activity.EventId;
import com.firstclub.membership.domain.subscription.UserId;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

@Component
public class ActivityEventMapper {

    private final Map<Class<?>, Function<ActivityEventRequest, ActivityEvent>> handlers = Map.of(
            OrderPlacedRequest.class,   req -> fromOrderPlaced((OrderPlacedRequest) req),
            OrderCancelledRequest.class, req -> fromOrderCancelled((OrderCancelledRequest) req),
            CohortAssignedRequest.class, req -> fromCohortAssigned((CohortAssignedRequest) req)
    );

    public ActivityEvent toActivityEvent(ActivityEventRequest request) {
        Function<ActivityEventRequest, ActivityEvent> handler = handlers.get(request.getClass());
        if (handler == null) {
            throw new IllegalArgumentException("No handler for event type: " + request.getClass().getSimpleName());
        }
        return handler.apply(request);
    }

    private ActivityEvent fromOrderPlaced(OrderPlacedRequest r) {
        return new ActivityEvent(resolveId(r), UserId.of(r.userId()), ActivityEventType.ORDER_PLACED,
                resolveTimestamp(r), r.amount(), Set.of());
    }

    private ActivityEvent fromOrderCancelled(OrderCancelledRequest r) {
        return new ActivityEvent(resolveId(r), UserId.of(r.userId()), ActivityEventType.ORDER_CANCELLED,
                resolveTimestamp(r), r.amount(), Set.of());
    }

    private ActivityEvent fromCohortAssigned(CohortAssignedRequest r) {
        return new ActivityEvent(resolveId(r), UserId.of(r.userId()), ActivityEventType.COHORT_ASSIGNED,
                resolveTimestamp(r), null, r.cohorts() != null ? r.cohorts() : Set.of());
    }

    private static EventId resolveId(ActivityEventRequest r) {
        return r.eventId() != null ? EventId.of(r.eventId()) : EventId.generate();
    }

    private static Instant resolveTimestamp(ActivityEventRequest r) {
        return r.occurredAt() != null ? r.occurredAt() : Instant.now();
    }
}

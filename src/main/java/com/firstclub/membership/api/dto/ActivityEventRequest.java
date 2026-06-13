package com.firstclub.membership.api.dto;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Instant;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = OrderPlacedRequest.class, name = "ORDER_PLACED"),
        @JsonSubTypes.Type(value = OrderCancelledRequest.class, name = "ORDER_CANCELLED"),
        @JsonSubTypes.Type(value = CohortAssignedRequest.class, name = "COHORT_ASSIGNED")
})
public sealed interface ActivityEventRequest
        permits OrderPlacedRequest, OrderCancelledRequest, CohortAssignedRequest {

    String eventId();
    String userId();
    Instant occurredAt();
}

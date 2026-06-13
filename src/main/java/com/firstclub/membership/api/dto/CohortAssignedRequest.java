package com.firstclub.membership.api.dto;

import java.time.Instant;
import java.util.Set;

public record CohortAssignedRequest(
        String eventId,
        String userId,
        Instant occurredAt,
        Set<String> cohorts
) implements ActivityEventRequest {}

package com.firstclub.membership.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record OrderCancelledRequest(
        String eventId,
        String userId,
        Instant occurredAt,
        BigDecimal amount
) implements ActivityEventRequest {}

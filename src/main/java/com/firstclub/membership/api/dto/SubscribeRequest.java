package com.firstclub.membership.api.dto;

public record SubscribeRequest(
        String userId,
        String planId,
        String tierId
) {}

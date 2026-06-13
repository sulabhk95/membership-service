package com.firstclub.membership.repository;

import com.firstclub.membership.domain.activity.EventId;

public interface ProcessedEventRepository {

    boolean isProcessed(EventId eventId);

    void markProcessed(EventId eventId);

    void remove(EventId eventId);
}

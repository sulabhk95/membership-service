package com.firstclub.membership.repository.inmemory;

import com.firstclub.membership.domain.activity.EventId;
import com.firstclub.membership.repository.ProcessedEventRepository;
import org.springframework.stereotype.Repository;

import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryProcessedEventRepository implements ProcessedEventRepository {

    private final ConcurrentHashMap<String, Boolean> processedEvents = new ConcurrentHashMap<>();

    @Override
    public boolean isProcessed(EventId eventId) {
        return processedEvents.containsKey(eventId.value());
    }

    @Override
    public void markProcessed(EventId eventId) {
        processedEvents.put(eventId.value(), Boolean.TRUE);
    }

    @Override
    public void remove(EventId eventId) {
        processedEvents.remove(eventId.value());
    }
}

package com.chubb.claims_management.events;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OutboxEventStore {
    private final OutboxEventRepository events;

    public OutboxEventStore(OutboxEventRepository events) {
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<OutboxEvent> findPending() {
        return events.findTop100ByPublishedAtIsNullOrderByOccurredAtAsc();
    }

    @Transactional
    public void markPublished(UUID eventId, Instant publishedAt) {
        findEvent(eventId).markPublished(publishedAt);
    }

    @Transactional
    public void recordFailure(UUID eventId, String error) {
        findEvent(eventId).recordFailure(error);
    }

    private OutboxEvent findEvent(UUID eventId) {
        return events.findById(eventId)
                .orElseThrow(() -> new IllegalStateException("Outbox event not found: " + eventId));
    }
}

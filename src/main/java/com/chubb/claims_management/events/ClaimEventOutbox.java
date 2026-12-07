package com.chubb.claims_management.events;

import com.chubb.claims_management.claim.domain.Claim;
import com.chubb.claims_management.claim.domain.ClaimActivityType;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class ClaimEventOutbox {
    public static final String EVENT_TYPE = "claim.lifecycle.v1";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private final OutboxEventRepository events;

    public ClaimEventOutbox(OutboxEventRepository events) {
        this.events = events;
    }

    @Transactional
    public void record(Claim claim, ClaimActivityType activityType, Instant occurredAt) {
        UUID eventId = UUID.randomUUID();
        ClaimLifecycleEvent event = new ClaimLifecycleEvent(
                eventId,
                claim.getId(),
                claim.getClaimNumber(),
                EVENT_TYPE,
                activityType.name(),
                claim.getStatus().name(),
                claim.getMarket().name(),
                claim.getType().name(),
                occurredAt.toString()
        );

        try {
            events.save(new OutboxEvent(
                    eventId,
                    claim.getId(),
                    EVENT_TYPE,
                    OBJECT_MAPPER.writeValueAsString(event),
                    occurredAt
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize claim lifecycle event", exception);
        }
    }
}

package com.chubb.claims_management.events;

import java.util.UUID;

public record ClaimLifecycleEvent(
        UUID eventId,
        UUID claimId,
        String claimNumber,
        String eventType,
        String activityType,
        String status,
        String market,
        String claimType,
        String occurredAt
) {
}

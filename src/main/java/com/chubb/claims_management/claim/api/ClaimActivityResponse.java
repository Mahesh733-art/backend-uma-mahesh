package com.chubb.claims_management.claim.api;

import com.chubb.claims_management.claim.domain.ClaimActivity;
import com.chubb.claims_management.claim.domain.ClaimActivityType;

import java.time.Instant;
import java.util.UUID;

public record ClaimActivityResponse(
        UUID id,
        ClaimActivityType type,
        String actor,
        String details,
        Instant createdAt
) {
    public static ClaimActivityResponse from(ClaimActivity activity) {
        return new ClaimActivityResponse(
                activity.getId(), activity.getType(), activity.getActor(),
                activity.getDetails(), activity.getCreatedAt()
        );
    }
}

package com.chubb.claims_management.claim.api;

import com.chubb.claims_management.claim.domain.Claim;
import com.chubb.claims_management.claim.domain.ClaimStatus;
import com.chubb.claims_management.claim.domain.ClaimType;
import com.chubb.claims_management.claim.domain.Market;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record ClaimResponse(
        UUID id,
        String claimNumber,
        String claimantName,
        String claimantEmail,
        Market market,
        ClaimType type,
        ClaimStatus status,
        LocalDate incidentDate,
        String incidentDescription,
        String assignedOfficer,
        String currency,
        BigDecimal estimatedLiability,
        BigDecimal settlementAmount,
        Instant submittedAt,
        Instant updatedAt,
        long version
) {
    public static ClaimResponse from(Claim claim) {
        return new ClaimResponse(
                claim.getId(), claim.getClaimNumber(), claim.getClaimantName(), claim.getClaimantEmail(),
                claim.getMarket(), claim.getType(), claim.getStatus(), claim.getIncidentDate(),
                claim.getIncidentDescription(), claim.getAssignedOfficer(), claim.getCurrency(),
                claim.getEstimatedLiability(), claim.getSettlementAmount(), claim.getSubmittedAt(),
                claim.getUpdatedAt(), claim.getVersion()
        );
    }
}

package com.chubb.claims_management.workload.api;

import com.chubb.claims_management.claim.domain.ClaimStatus;
import com.chubb.claims_management.claim.domain.Market;
import com.chubb.claims_management.claim.persistence.ClaimRepository;

import java.math.BigDecimal;

public record WorkloadSummaryResponse(
        Market market,
        String currency,
        String assignedOfficer,
        ClaimStatus status,
        Long claimCount,
        BigDecimal exposure
) {
    public static WorkloadSummaryResponse from(ClaimRepository.WorkloadRow row) {
        return new WorkloadSummaryResponse(
                row.getMarket(), row.getCurrency(), row.getAssignedOfficer(),
                row.getStatus(), row.getClaimCount(), row.getExposure()
        );
    }
}

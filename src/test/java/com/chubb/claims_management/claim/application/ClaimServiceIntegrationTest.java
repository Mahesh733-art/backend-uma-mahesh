package com.chubb.claims_management.claim.application;

import com.chubb.claims_management.claim.api.ClaimSubmissionRequest;
import com.chubb.claims_management.claim.domain.Claim;
import com.chubb.claims_management.claim.domain.ClaimActivityType;
import com.chubb.claims_management.claim.domain.ClaimDecision;
import com.chubb.claims_management.claim.domain.ClaimStatus;
import com.chubb.claims_management.claim.domain.ClaimType;
import com.chubb.claims_management.claim.domain.Market;
import com.chubb.claims_management.claim.persistence.ClaimActivityRepository;
import com.chubb.claims_management.claim.persistence.ClaimRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class ClaimServiceIntegrationTest {
    @Autowired
    private ClaimService claimService;

    @Autowired
    private ClaimRepository claims;

    @Autowired
    private ClaimActivityRepository activities;

    @BeforeEach
    void clearDatabase() {
        activities.deleteAll();
        claims.deleteAll();
    }

    @Test
    void recordsWorkflowAndReportsOpenExposureByMarketAndCurrency() {
        Claim claim = claimService.submit(new ClaimSubmissionRequest(
                "Test claimant", "claimant@example.com", Market.SG, ClaimType.MOTOR,
                LocalDate.now().minusDays(1), "Vehicle damage", "SGD",
                new BigDecimal("1500.00")
        ));

        claimService.assign(claim.getId(), "officer-1");
        claimService.startReview(claim.getId(), "officer-1", "Review started");
        assertEquals(1L, claimService.search(null, null, null, 0, 20).getTotalElements());
        var workload = claimService.workload(Market.SG);
        assertEquals(1, workload.size());
        assertEquals(ClaimStatus.IN_REVIEW, workload.get(0).getStatus());
        assertEquals(1L, workload.get(0).getClaimCount());
        assertEquals(new BigDecimal("1500.0000"), workload.get(0).getExposure());

        claimService.requestInformation(claim.getId(), "officer-1", "Please provide photos");
        claimService.provideInformation(claim.getId(), "Photos uploaded");
        claimService.decide(claim.getId(), "officer-1", ClaimDecision.APPROVE, "Covered event");
        claimService.settle(claim.getId(), "officer-1", new BigDecimal("1250.00"));

        assertEquals(ClaimStatus.SETTLED, claimService.get(claim.getId()).getStatus());
        assertTrue(claimService.workload(Market.SG).isEmpty());
        assertEquals(7, claimService.getActivities(claim.getId()).size());
        assertEquals(ClaimActivityType.SETTLED,
                claimService.getActivities(claim.getId()).get(6).getType());
    }
}

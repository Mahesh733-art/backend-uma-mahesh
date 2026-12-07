package com.chubb.claims_management.claim.domain;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ClaimLifecycleTest {
    private final Instant now = Instant.parse("2026-12-07T10:00:00Z");

    @Test
    void claimCanMoveThroughInformationRequestAndSettlement() {
        Claim claim = newClaim();
        claim.assignTo("officer-1", now);
        claim.startReview("officer-1", now);
        claim.requestInformation("officer-1", now);
        claim.provideInformation(now);
        claim.decide("officer-1", ClaimDecision.APPROVE, now);
        claim.settle("officer-1", new BigDecimal("1250.00"), now);

        assertEquals(ClaimStatus.SETTLED, claim.getStatus());
        assertEquals(new BigDecimal("1250.00"), claim.getSettlementAmount());
    }

    @Test
    void onlyAssignedOfficerCanStartReview() {
        Claim claim = newClaim();
        claim.assignTo("officer-1", now);

        assertThrows(InvalidClaimTransitionException.class, () -> claim.startReview("officer-2", now));
        assertEquals(ClaimStatus.SUBMITTED, claim.getStatus());
    }

    @Test
    void officerCanPickUpOnlyAnUnassignedSubmittedClaim() {
        Claim claim = newClaim();
        claim.pickUp("officer-1", now);

        assertEquals("officer-1", claim.getAssignedOfficer());
        assertThrows(InvalidClaimTransitionException.class, () -> claim.pickUp("officer-2", now));
    }

    @Test
    void cannotSettleBeforeApproval() {
        Claim claim = newClaim();
        claim.assignTo("officer-1", now);

        assertThrows(InvalidClaimTransitionException.class,
                () -> claim.settle("officer-1", new BigDecimal("10.00"), now));
        assertEquals(ClaimStatus.SUBMITTED, claim.getStatus());
    }

    private Claim newClaim() {
        return new Claim("Test claimant", "claimant@example.com", Market.SG, ClaimType.MOTOR,
                LocalDate.of(2026, 12, 1), "Vehicle damage", "SGD",
                new BigDecimal("1500.00"), now);
    }
}

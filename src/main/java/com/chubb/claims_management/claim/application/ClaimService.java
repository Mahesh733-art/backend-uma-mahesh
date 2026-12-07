package com.chubb.claims_management.claim.application;

import com.chubb.claims_management.claim.api.ClaimSubmissionRequest;
import com.chubb.claims_management.claim.domain.Claim;
import com.chubb.claims_management.claim.domain.ClaimActivity;
import com.chubb.claims_management.claim.domain.ClaimActivityType;
import com.chubb.claims_management.claim.domain.ClaimDecision;
import com.chubb.claims_management.claim.domain.ClaimStatus;
import com.chubb.claims_management.claim.domain.Market;
import com.chubb.claims_management.claim.persistence.ClaimActivityRepository;
import com.chubb.claims_management.claim.persistence.ClaimRepository;
import com.chubb.claims_management.events.ClaimEventOutbox;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ClaimService {
    private final ClaimRepository claims;
    private final ClaimActivityRepository activities;
    private final ClaimEventOutbox eventOutbox;

    public ClaimService(ClaimRepository claims, ClaimActivityRepository activities,
                        ClaimEventOutbox eventOutbox) {
        this.claims = claims;
        this.activities = activities;
        this.eventOutbox = eventOutbox;
    }

    public Claim submit(ClaimSubmissionRequest request, String claimantEmail) {
        Instant now = Instant.now();
        Claim claim = new Claim(
                request.claimantName(), claimantEmail, request.market(), request.type(),
                request.incidentDate(), request.incidentDescription(), request.currency(),
                request.estimatedLiability(), now
        );
        claims.save(claim);
        addActivity(claim, ClaimActivityType.SUBMITTED, claimantEmail, "Claim submitted", now);
        return claim;
    }

    @Transactional(readOnly = true)
    public Claim get(UUID id, String actor, ClaimAccessLevel accessLevel) {
        return findClaimForActor(id, actor, accessLevel);
    }

    @Transactional(readOnly = true)
    public Page<Claim> search(ClaimStatus status, Market market, String officer, int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException("page must be non-negative and size must be between 1 and 100");
        }
        return claims.search(status, market, normalize(officer),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "submittedAt")));
    }

    @Transactional(readOnly = true)
    public List<ClaimActivity> getActivities(UUID id, String actor, ClaimAccessLevel accessLevel) {
        findClaimForActor(id, actor, accessLevel);
        return activities.findByClaimIdOrderByCreatedAtAsc(id);
    }

    public Claim assign(UUID id, String officerId) {
        Claim claim = findClaim(id);
        Instant now = Instant.now();
        claim.assignTo(officerId, now);
        claims.save(claim);
        addActivity(claim, ClaimActivityType.ASSIGNED, officerId, "Assigned to " + officerId, now);
        return claim;
    }

    public Claim pickUp(UUID id, String officerId) {
        Claim claim = findClaim(id);
        Instant now = Instant.now();
        claim.pickUp(officerId, now);
        claims.save(claim);
        addActivity(claim, ClaimActivityType.ASSIGNED, officerId, "Picked up by " + officerId, now);
        return claim;
    }

    public Claim startReview(UUID id, String officerId, String details) {
        Claim claim = findClaim(id);
        Instant now = Instant.now();
        claim.startReview(officerId, now);
        claims.save(claim);
        addActivity(claim, ClaimActivityType.REVIEW_STARTED, officerId, details, now);
        return claim;
    }

    public Claim requestInformation(UUID id, String officerId, String details) {
        Claim claim = findClaim(id);
        Instant now = Instant.now();
        claim.requestInformation(officerId, now);
        claims.save(claim);
        addActivity(claim, ClaimActivityType.INFORMATION_REQUESTED, officerId, details, now);
        return claim;
    }

    public Claim provideInformation(UUID id, String claimantEmail, String details) {
        Claim claim = findClaimForActor(id, claimantEmail, ClaimAccessLevel.CLAIMANT);
        Instant now = Instant.now();
        claim.provideInformation(now);
        claims.save(claim);
        addActivity(claim, ClaimActivityType.INFORMATION_PROVIDED,
                claim.getClaimantEmail(), details, now);
        return claim;
    }

    public Claim decide(UUID id, String officerId, ClaimDecision decision, String rationale) {
        Claim claim = findClaim(id);
        Instant now = Instant.now();
        claim.decide(officerId, decision, now);
        claims.save(claim);
        ClaimActivityType activityType = decision == ClaimDecision.APPROVE
                ? ClaimActivityType.APPROVED : ClaimActivityType.REJECTED;
        addActivity(claim, activityType, officerId, rationale, now);
        return claim;
    }

    public Claim settle(UUID id, String officerId, BigDecimal amount) {
        Claim claim = findClaim(id);
        Instant now = Instant.now();
        claim.settle(officerId, amount, now);
        claims.save(claim);
        addActivity(claim, ClaimActivityType.SETTLED, officerId,
                "Settled " + amount.toPlainString() + " " + claim.getCurrency(), now);
        return claim;
    }

    @Transactional(readOnly = true)
    public List<ClaimRepository.WorkloadRow> workload(Market market, String officer) {
        return claims.summarizeWorkload(List.of(ClaimStatus.REJECTED, ClaimStatus.SETTLED),
                market, normalize(officer));
    }

    private Claim findClaim(UUID id) {
        return claims.findById(id).orElseThrow(() -> new ClaimNotFoundException(id));
    }

    private Claim findClaimForActor(UUID id, String actor, ClaimAccessLevel accessLevel) {
        Claim claim = findClaim(id);
        boolean authorized = switch (accessLevel) {
            case CLAIMANT -> claim.getClaimantEmail().equalsIgnoreCase(actor);
            case CLAIMS_OFFICER -> claim.getAssignedOfficer() != null
                    && claim.getAssignedOfficer().equalsIgnoreCase(actor);
            case CLAIMS_MANAGER -> true;
        };
        if (!authorized) {
            throw new ClaimAccessDeniedException();
        }
        return claim;
    }

    private void addActivity(Claim claim, ClaimActivityType type, String actor, String details, Instant now) {
        activities.save(new ClaimActivity(claim, type, actor, details, now));
        eventOutbox.record(claim, type, now);
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

package com.chubb.claims_management.claim.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Locale;
import java.util.UUID;

@Entity
@Table(name = "claims", indexes = {
        @Index(name = "idx_claims_status_submitted", columnList = "status, submitted_at"),
        @Index(name = "idx_claims_market_status", columnList = "market, status"),
        @Index(name = "idx_claims_officer_status", columnList = "assigned_officer, status")
})
public class Claim {
    @Id
    private UUID id;

    @Column(name = "claim_number", nullable = false, unique = true, length = 40)
    private String claimNumber;

    @Column(name = "claimant_name", nullable = false, length = 120)
    private String claimantName;

    @Column(name = "claimant_email", nullable = false, length = 254)
    private String claimantEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 2)
    private Market market;

    @Enumerated(EnumType.STRING)
    @Column(name = "claim_type", nullable = false, length = 20)
    private ClaimType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ClaimStatus status;

    @Column(name = "incident_date", nullable = false)
    private LocalDate incidentDate;

    @Column(name = "incident_description", nullable = false, length = 2000)
    private String incidentDescription;

    @Column(name = "assigned_officer", length = 120)
    private String assignedOfficer;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(name = "estimated_liability", nullable = false, precision = 19, scale = 4)
    private BigDecimal estimatedLiability;

    @Column(name = "settlement_amount", precision = 19, scale = 4)
    private BigDecimal settlementAmount;

    @Column(name = "submitted_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    private Instant submittedAt;

    @Column(name = "updated_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    private Instant updatedAt;

    @Version
    @Column(nullable = false)
    private long version;

    protected Claim() {
    }

    public Claim(String claimantName, String claimantEmail, Market market, ClaimType type,
                 LocalDate incidentDate, String incidentDescription, String currency,
                 BigDecimal estimatedLiability, Instant now) {
        this.id = UUID.randomUUID();
        this.claimNumber = "CLM-" + id.toString().toUpperCase(Locale.ROOT);
        this.claimantName = claimantName;
        this.claimantEmail = claimantEmail;
        this.market = market;
        this.type = type;
        this.status = ClaimStatus.SUBMITTED;
        this.incidentDate = incidentDate;
        this.incidentDescription = incidentDescription;
        this.currency = currency;
        this.estimatedLiability = estimatedLiability;
        this.submittedAt = now;
        this.updatedAt = now;
    }

    public void assignTo(String officerId, Instant now) {
        if (status != ClaimStatus.SUBMITTED && status != ClaimStatus.IN_REVIEW) {
            throw invalidTransition("Assignment");
        }
        assignedOfficer = officerId;
        touch(now);
    }

    public void pickUp(String officerId, Instant now) {
        if (status != ClaimStatus.SUBMITTED || assignedOfficer != null) {
            throw new InvalidClaimTransitionException("Claim is not available for pickup");
        }
        assignedOfficer = officerId;
        touch(now);
    }

    public void startReview(String officerId, Instant now) {
        requireAssignedOfficer(officerId);
        if (status != ClaimStatus.SUBMITTED) {
            throw invalidTransition("Starting review");
        }
        status = ClaimStatus.IN_REVIEW;
        touch(now);
    }

    public void requestInformation(String officerId, Instant now) {
        requireAssignedOfficer(officerId);
        if (status != ClaimStatus.IN_REVIEW) {
            throw invalidTransition("Requesting information");
        }
        status = ClaimStatus.AWAITING_INFORMATION;
        touch(now);
    }

    public void provideInformation(Instant now) {
        if (status != ClaimStatus.AWAITING_INFORMATION) {
            throw invalidTransition("Providing information");
        }
        status = ClaimStatus.IN_REVIEW;
        touch(now);
    }

    public void decide(String officerId, ClaimDecision decision, Instant now) {
        requireAssignedOfficer(officerId);
        if (status != ClaimStatus.IN_REVIEW) {
            throw invalidTransition("Deciding a claim");
        }
        status = decision == ClaimDecision.APPROVE ? ClaimStatus.APPROVED : ClaimStatus.REJECTED;
        touch(now);
    }

    public void settle(String officerId, BigDecimal amount, Instant now) {
        requireAssignedOfficer(officerId);
        if (status != ClaimStatus.APPROVED) {
            throw invalidTransition("Settling a claim");
        }
        settlementAmount = amount;
        status = ClaimStatus.SETTLED;
        touch(now);
    }

    private void requireAssignedOfficer(String officerId) {
        if (assignedOfficer == null || !assignedOfficer.equals(officerId)) {
            throw new InvalidClaimTransitionException("Only the assigned officer can perform this action");
        }
    }

    private InvalidClaimTransitionException invalidTransition(String action) {
        return new InvalidClaimTransitionException(action + " is not allowed while claim is " + status);
    }

    private void touch(Instant now) {
        updatedAt = now;
    }

    public UUID getId() { return id; }
    public String getClaimNumber() { return claimNumber; }
    public String getClaimantName() { return claimantName; }
    public String getClaimantEmail() { return claimantEmail; }
    public Market getMarket() { return market; }
    public ClaimType getType() { return type; }
    public ClaimStatus getStatus() { return status; }
    public LocalDate getIncidentDate() { return incidentDate; }
    public String getIncidentDescription() { return incidentDescription; }
    public String getAssignedOfficer() { return assignedOfficer; }
    public String getCurrency() { return currency; }
    public BigDecimal getEstimatedLiability() { return estimatedLiability; }
    public BigDecimal getSettlementAmount() { return settlementAmount; }
    public Instant getSubmittedAt() { return submittedAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public long getVersion() { return version; }
}

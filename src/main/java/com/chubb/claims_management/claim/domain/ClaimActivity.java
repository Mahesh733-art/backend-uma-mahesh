package com.chubb.claims_management.claim.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "claim_activities", indexes = {
        @Index(name = "idx_claim_activities_claim_created", columnList = "claim_id, created_at")
})
public class ClaimActivity {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @Enumerated(EnumType.STRING)
    @Column(name = "activity_type", nullable = false, length = 30)
    private ClaimActivityType type;

    @Column(nullable = false, length = 120)
    private String actor;

    @Column(nullable = false, length = 2000)
    private String details;

    @Column(name = "created_at", nullable = false)
    @JdbcTypeCode(SqlTypes.TIMESTAMP_WITH_TIMEZONE)
    private Instant createdAt;

    protected ClaimActivity() {
    }

    public ClaimActivity(Claim claim, ClaimActivityType type, String actor, String details, Instant createdAt) {
        this.id = UUID.randomUUID();
        this.claim = claim;
        this.type = type;
        this.actor = actor;
        this.details = details;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public Claim getClaim() { return claim; }
    public ClaimActivityType getType() { return type; }
    public String getActor() { return actor; }
    public String getDetails() { return details; }
    public Instant getCreatedAt() { return createdAt; }
}

package com.chubb.claims_management.claim.persistence;

import com.chubb.claims_management.claim.domain.ClaimActivity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ClaimActivityRepository extends JpaRepository<ClaimActivity, UUID> {
    List<ClaimActivity> findByClaimIdOrderByCreatedAtAsc(UUID claimId);
}

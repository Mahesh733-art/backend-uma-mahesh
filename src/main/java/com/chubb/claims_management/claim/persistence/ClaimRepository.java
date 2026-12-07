package com.chubb.claims_management.claim.persistence;

import com.chubb.claims_management.claim.domain.Claim;
import com.chubb.claims_management.claim.domain.ClaimStatus;
import com.chubb.claims_management.claim.domain.Market;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClaimRepository extends JpaRepository<Claim, UUID> {
    Optional<Claim> findByClaimNumber(String claimNumber);

    @Query("""
            select c from Claim c
            where (:status is null or c.status = :status)
              and (:market is null or c.market = :market)
              and (:officer is null or c.assignedOfficer = :officer)
            """)
    Page<Claim> search(@Param("status") ClaimStatus status,
                       @Param("market") Market market,
                       @Param("officer") String officer,
                       Pageable pageable);

    interface WorkloadRow {
        Market getMarket();
        String getCurrency();
        String getAssignedOfficer();
        ClaimStatus getStatus();
        Long getClaimCount();
        java.math.BigDecimal getExposure();
    }

    @Query("""
            select c.market as market,
                   c.currency as currency,
                   c.assignedOfficer as assignedOfficer,
                   c.status as status,
                   count(c.id) as claimCount,
                   sum(c.estimatedLiability) as exposure
            from Claim c
            where c.status not in :closedStatuses
              and (:market is null or c.market = :market)
              and (:officer is null or c.assignedOfficer = :officer)
            group by c.market, c.currency, c.assignedOfficer, c.status
            order by c.market, c.currency, c.assignedOfficer, c.status
            """)
    List<WorkloadRow> summarizeWorkload(@Param("closedStatuses") List<ClaimStatus> closedStatuses,
                                        @Param("market") Market market,
                                        @Param("officer") String officer);
}

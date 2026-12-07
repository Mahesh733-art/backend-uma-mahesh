package com.chubb.claims_management.workload.api;

import com.chubb.claims_management.claim.application.ClaimService;
import com.chubb.claims_management.claim.domain.Market;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/workload")
public class WorkloadController {
    private final ClaimService claimService;

    public WorkloadController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @GetMapping
    public List<WorkloadSummaryResponse> workload(@RequestParam(required = false) Market market) {
        return claimService.workload(market).stream().map(WorkloadSummaryResponse::from).toList();
    }
}

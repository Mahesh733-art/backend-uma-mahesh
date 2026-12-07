package com.chubb.claims_management.claim.api;

import com.chubb.claims_management.claim.application.ClaimService;
import com.chubb.claims_management.claim.application.ClaimAccessLevel;
import com.chubb.claims_management.claim.domain.Claim;
import com.chubb.claims_management.claim.domain.ClaimDecision;
import com.chubb.claims_management.claim.domain.ClaimStatus;
import com.chubb.claims_management.claim.domain.Market;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/claims")
public class ClaimController {
    private final ClaimService claimService;

    public ClaimController(ClaimService claimService) {
        this.claimService = claimService;
    }

    @PostMapping
    public ResponseEntity<ClaimResponse> submit(@Valid @RequestBody ClaimSubmissionRequest request,
                                                Authentication authentication) {
        Claim claim = claimService.submit(request, authentication.getName());
        return ResponseEntity.created(URI.create("/api/v1/claims/" + claim.getId()))
                .body(ClaimResponse.from(claim));
    }

    @GetMapping
    public PageResponse<ClaimResponse> search(
            @RequestParam(required = false) ClaimStatus status,
            @RequestParam(required = false) Market market,
            @RequestParam(required = false) String officer,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication authentication) {
        String officerFilter = hasRole(authentication, "CLAIMS_MANAGER") ? officer : authentication.getName();
        Page<Claim> result = claimService.search(status, market, officerFilter, page, size);
        return PageResponse.from(result.map(ClaimResponse::from));
    }

    @GetMapping("/{id}")
    public ClaimResponse get(@PathVariable UUID id, Authentication authentication) {
        return ClaimResponse.from(claimService.get(id, authentication.getName(), accessLevel(authentication)));
    }

    @GetMapping("/{id}/activities")
    public List<ClaimActivityResponse> activities(@PathVariable UUID id, Authentication authentication) {
        return claimService.getActivities(id, authentication.getName(), accessLevel(authentication))
                .stream().map(ClaimActivityResponse::from).toList();
    }

    @PostMapping("/{id}/assignment")
    public ClaimResponse assign(@PathVariable UUID id, @Valid @RequestBody AssignClaimRequest request) {
        return ClaimResponse.from(claimService.assign(id, request.officerId().trim()));
    }

    @PostMapping("/{id}/pickup")
    public ClaimResponse pickUp(@PathVariable UUID id, Authentication authentication) {
        return ClaimResponse.from(claimService.pickUp(id, authentication.getName()));
    }

    @PostMapping("/{id}/review")
    public ClaimResponse startReview(@PathVariable UUID id, @Valid @RequestBody OfficerActionRequest request,
                                     Authentication authentication) {
        return ClaimResponse.from(
                claimService.startReview(id, authentication.getName(), request.details().trim())
        );
    }

    @PostMapping("/{id}/information-requests")
    public ClaimResponse requestInformation(@PathVariable UUID id,
                                            @Valid @RequestBody OfficerActionRequest request,
                                            Authentication authentication) {
        return ClaimResponse.from(
                claimService.requestInformation(id, authentication.getName(), request.details().trim())
        );
    }

    @PostMapping("/{id}/information")
    public ClaimResponse provideInformation(@PathVariable UUID id,
                                            @Valid @RequestBody ProvideInformationRequest request,
                                            Authentication authentication) {
        return ClaimResponse.from(claimService.provideInformation(
                id, authentication.getName(), request.details().trim()
        ));
    }

    @PostMapping("/{id}/decisions")
    public ClaimResponse decide(@PathVariable UUID id, @Valid @RequestBody DecisionRequest request,
                                Authentication authentication) {
        return ClaimResponse.from(claimService.decide(
                id, authentication.getName(), request.decision(), request.rationale().trim()
        ));
    }

    @PostMapping("/{id}/settlement")
    public ClaimResponse settle(@PathVariable UUID id, @Valid @RequestBody SettlementRequest request,
                                Authentication authentication) {
        return ClaimResponse.from(
                claimService.settle(id, authentication.getName(), request.amount())
        );
    }

    private ClaimAccessLevel accessLevel(Authentication authentication) {
        if (hasRole(authentication, "CLAIMS_MANAGER")) {
            return ClaimAccessLevel.CLAIMS_MANAGER;
        }
        if (hasRole(authentication, "CLAIMS_OFFICER")) {
            return ClaimAccessLevel.CLAIMS_OFFICER;
        }
        return ClaimAccessLevel.CLAIMANT;
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(authority -> authority.equals("ROLE_" + role));
    }
}

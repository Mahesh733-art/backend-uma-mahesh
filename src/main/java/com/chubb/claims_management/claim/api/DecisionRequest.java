package com.chubb.claims_management.claim.api;

import com.chubb.claims_management.claim.domain.ClaimDecision;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DecisionRequest(
        @NotBlank @Size(max = 120) String officerId,
        @NotNull ClaimDecision decision,
        @NotBlank @Size(max = 2000) String rationale
) {
}

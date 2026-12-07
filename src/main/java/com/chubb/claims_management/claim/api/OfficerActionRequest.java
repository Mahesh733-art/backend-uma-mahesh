package com.chubb.claims_management.claim.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OfficerActionRequest(
        @NotBlank @Size(max = 120) String officerId,
        @NotBlank @Size(max = 2000) String details
) {
}

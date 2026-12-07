package com.chubb.claims_management.claim.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProvideInformationRequest(@NotBlank @Size(max = 2000) String details) {
}

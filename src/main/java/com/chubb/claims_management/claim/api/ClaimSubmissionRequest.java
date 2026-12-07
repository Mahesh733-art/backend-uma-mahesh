package com.chubb.claims_management.claim.api;

import com.chubb.claims_management.claim.domain.ClaimType;
import com.chubb.claims_management.claim.domain.Market;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ClaimSubmissionRequest(
        @NotBlank @Size(max = 120) String claimantName,
        @NotBlank @Email @Size(max = 254) String claimantEmail,
        @NotNull Market market,
        @NotNull ClaimType type,
        @NotNull @PastOrPresent LocalDate incidentDate,
        @NotBlank @Size(max = 2000) String incidentDescription,
        @NotBlank @Pattern(regexp = "[A-Z]{3}", message = "must be an uppercase ISO-style currency code")
        String currency,
        @NotNull @DecimalMin("0.00") @Digits(integer = 15, fraction = 4) BigDecimal estimatedLiability
) {
}

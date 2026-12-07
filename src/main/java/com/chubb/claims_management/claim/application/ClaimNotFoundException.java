package com.chubb.claims_management.claim.application;

import java.util.UUID;

public class ClaimNotFoundException extends RuntimeException {
    public ClaimNotFoundException(UUID id) {
        super("Claim " + id + " was not found");
    }
}

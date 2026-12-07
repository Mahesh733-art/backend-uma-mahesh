package com.chubb.claims_management.claim.application;

public class ClaimAccessDeniedException extends RuntimeException {
    public ClaimAccessDeniedException() {
        super("You are not authorized to access this claim");
    }
}

package com.chubb.claims_management.claim.domain;

public class InvalidClaimTransitionException extends RuntimeException {
    public InvalidClaimTransitionException(String message) {
        super(message);
    }
}

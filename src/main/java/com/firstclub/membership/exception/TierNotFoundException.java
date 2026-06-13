package com.firstclub.membership.exception;

public class TierNotFoundException extends RuntimeException {

    public TierNotFoundException(String tierId) {
        super("Tier not found with id: " + tierId);
    }
}

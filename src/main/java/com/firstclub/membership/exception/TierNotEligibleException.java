package com.firstclub.membership.exception;

public class TierNotEligibleException extends RuntimeException {

    public TierNotEligibleException(String userId, String tierName) {
        super("User " + userId + " is not eligible for tier " + tierName);
    }

    public TierNotEligibleException(String message) {
        super(message);
    }
}

package com.firstclub.membership.exception;

public class PlanNotFoundException extends RuntimeException {

    public PlanNotFoundException(String planId) {
        super("Plan not found with id: " + planId);
    }
}

package com.firstclub.membership.exception;

public class SubscriptionNotFoundException extends RuntimeException {

    public SubscriptionNotFoundException(String subscriptionId) {
        super("Subscription not found with id: " + subscriptionId);
    }
}

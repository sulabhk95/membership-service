package com.firstclub.membership.exception;

public class AlreadySubscribedException extends RuntimeException {

    public AlreadySubscribedException(String userId) {
        super("User " + userId + " already has an active subscription");
    }

    public AlreadySubscribedException(String message, Throwable cause) {
        super(message, cause);
    }
}

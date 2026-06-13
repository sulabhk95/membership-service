package com.firstclub.membership.exception;

public class OptimisticLockException extends RuntimeException {

    public OptimisticLockException(String entityType, Object entityId, long expectedVersion, long actualVersion) {
        super("Optimistic lock failure for " + entityType + " with id=" + entityId
                + ": expected version=" + expectedVersion + " but found version=" + actualVersion);
    }

    public OptimisticLockException(String message) {
        super(message);
    }
}

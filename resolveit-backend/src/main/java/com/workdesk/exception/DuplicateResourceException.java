package com.workdesk.exception;

/**
 * Thrown when attempting to create or update a resource with a duplicate unique field
 * (such as employee email or lookup name).
 */
public class DuplicateResourceException extends RuntimeException {

    public DuplicateResourceException(String message) {
        super(message);
    }
}

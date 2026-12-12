package com.workdesk.exception;

/**
 * Thrown when a requested domain entity (employee, ticket, category, priority, status) does not exist.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}

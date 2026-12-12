package com.workdesk.exception;

/**
 * Thrown when an operation violates referential integrity or historical preservation rules
 * (such as attempting to delete an employee or lookup value referenced by tickets/history).
 */
public class ResourceConflictException extends RuntimeException {

    public ResourceConflictException(String message) {
        super(message);
    }
}

package com.workdesk.exception;

/**
 * Thrown when an authenticated employee lacks permission for the requested resource or action.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}

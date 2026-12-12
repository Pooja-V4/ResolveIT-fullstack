package com.workdesk.exception;

/**
 * Thrown when a requested ticket status transition violates the WORKDESK workflow rules.
 */
public class InvalidStatusTransitionException extends BusinessRuleException {

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}

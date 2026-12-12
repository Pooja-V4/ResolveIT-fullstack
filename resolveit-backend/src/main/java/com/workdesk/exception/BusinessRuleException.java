package com.workdesk.exception;

/**
 * Thrown when a request fails domain business validation rules.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}

package com.workdesk.exception;

import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

/**
 * Standardized API error response contract returned across all REST endpoints
 * and security filter entry points.
 */
public record ErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> validationDetails
) {
    public static ErrorResponse of(HttpStatus httpStatus, String message, String path) {
        return of(httpStatus, message, path, Map.of());
    }

    public static ErrorResponse of(HttpStatus httpStatus,
                                   String message,
                                   String path,
                                   Map<String, String> validationDetails) {
        return new ErrorResponse(
                LocalDateTime.now(ZoneOffset.UTC),
                httpStatus.value(),
                httpStatus.getReasonPhrase(),
                message,
                path,
                validationDetails != null ? validationDetails : Map.of()
        );
    }
}

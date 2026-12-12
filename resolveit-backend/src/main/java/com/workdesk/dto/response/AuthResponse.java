package com.workdesk.dto.response;

/**
 * Authentication response containing issued JWT tokens and authenticated employee profile.
 */
public record AuthResponse(
        String accessToken,
        String refreshToken,
        String tokenType,
        long expiresInMs,
        EmployeeResponse employee
) {
}

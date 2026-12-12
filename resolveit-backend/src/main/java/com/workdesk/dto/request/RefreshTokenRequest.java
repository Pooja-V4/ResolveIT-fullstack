package com.workdesk.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for refreshing an expired JWT access token.
 */
public record RefreshTokenRequest(
        @NotBlank(message = "Refresh token is required")
        String refreshToken
) {
}

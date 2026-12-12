package com.workdesk.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Request payload for transitioning a ticket's status and recording history remarks.
 */
public record UpdateTicketStatusRequest(
        @NotNull(message = "Status ID is required")
        @Positive(message = "Status ID must be positive")
        Long statusId,

        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}

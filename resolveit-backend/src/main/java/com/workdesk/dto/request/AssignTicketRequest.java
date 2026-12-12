package com.workdesk.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Administrative request payload for assigning or reassigning a ticket to an active support agent.
 */
public record AssignTicketRequest(
        @NotNull(message = "Assigned agent ID is required")
        @Positive(message = "Assigned agent ID must be positive")
        Long agentId,

        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}

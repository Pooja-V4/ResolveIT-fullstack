package com.workdesk.dto.request;

import jakarta.validation.constraints.Size;

/**
 * Optional administrative request payload for unassigning a ticket.
 */
public record UnassignTicketRequest(
        @Size(max = 1000, message = "Remarks must not exceed 1000 characters")
        String remarks
) {
}

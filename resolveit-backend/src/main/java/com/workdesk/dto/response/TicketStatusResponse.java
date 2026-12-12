package com.workdesk.dto.response;

/**
 * Lookup response DTO for a ticket status.
 */
public record TicketStatusResponse(
        Long statusId,
        String statusName
) {
}

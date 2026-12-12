package com.workdesk.dto.response;

/**
 * Lookup response DTO for a ticket priority.
 */
public record PriorityResponse(
        Long priorityId,
        String priorityName
) {
}

package com.workdesk.dto.response;

import java.time.LocalDateTime;

/**
 * Ticket response DTO exposing flattened lookup and employee summary details.
 */
public record TicketResponse(
        Long ticketId,
        String title,
        String description,
        EmployeeSummaryResponse createdBy,
        EmployeeSummaryResponse assignedTo,
        CategoryResponse category,
        PriorityResponse priority,
        TicketStatusResponse status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}

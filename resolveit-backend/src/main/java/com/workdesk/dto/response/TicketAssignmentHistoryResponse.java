package com.workdesk.dto.response;

import java.time.LocalDateTime;

/**
 * Response DTO representing an immutable ticket assignment, reassignment, or unassignment event.
 */
public record TicketAssignmentHistoryResponse(
        Long assignmentHistoryId,
        Long ticketId,
        EmployeeSummaryResponse previousAgent,
        EmployeeSummaryResponse newAgent,
        EmployeeSummaryResponse changedBy,
        LocalDateTime changedAt,
        String remarks
) {
}

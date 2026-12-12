package com.workdesk.dto.response;

import java.time.LocalDateTime;

/**
 * Response DTO representing a single immutable ticket status transition record.
 */
public record TicketStatusHistoryResponse(
        Long historyId,
        Long ticketId,
        TicketStatusResponse previousStatus,
        TicketStatusResponse newStatus,
        EmployeeSummaryResponse changedBy,
        LocalDateTime changedAt,
        String remarks
) {
}

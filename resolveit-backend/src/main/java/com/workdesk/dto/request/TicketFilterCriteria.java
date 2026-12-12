package com.workdesk.dto.request;

/**
 * Filter, search, sort, and pagination parameters for querying tickets.
 */
public record TicketFilterCriteria(
        String search,
        String status,
        String priority,
        String category,
        Long employeeId,
        Long assignedTo,
        String fromDate,
        String toDate,
        String sortBy,
        String sortDirection,
        int page,
        int size
) {
    public static TicketFilterCriteria ofPage(int page, int size) {
        return new TicketFilterCriteria(
                null, null, null, null, null, null, null, null, "createdAt", "DESC", page, size
        );
    }
}

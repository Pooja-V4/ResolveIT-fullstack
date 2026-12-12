package com.workdesk.dto.response;

/**
 * Aggregated ticket statistics scoped to the authenticated user's role.
 */
public record DashboardSummaryResponse(
        long totalTickets,
        long openTickets,
        long inProgressTickets,
        long resolvedTickets,
        long closedTickets,
        long highPriorityTickets,
        long assignedToMeTickets
) {
}

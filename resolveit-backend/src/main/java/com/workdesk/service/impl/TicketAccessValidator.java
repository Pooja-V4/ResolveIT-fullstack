package com.workdesk.service.impl;

import com.workdesk.entity.Employee;
import com.workdesk.entity.Ticket;
import com.workdesk.enums.Role;
import com.workdesk.exception.ForbiddenException;

/**
 * Shared read-access authorization policy for ticket and ticket-history operations.
 */
final class TicketAccessValidator {

    private TicketAccessValidator() {
    }

    static void verifyReadAccess(Employee current, Ticket ticket) {
        if (current.getRole() == Role.ADMIN) {
            return;
        }
        boolean isCreator = ticket.getEmployee().getEmployeeId().equals(current.getEmployeeId());
        if (current.getRole() == Role.EMPLOYEE && isCreator) {
            return;
        }
        boolean isAssignee = ticket.getAssignedToEmployee() != null
                && ticket.getAssignedToEmployee().getEmployeeId().equals(current.getEmployeeId());
        if (current.getRole() == Role.SUPPORT_AGENT && (isAssignee || isCreator)) {
            return;
        }
        throw new ForbiddenException("You do not have permission to view this ticket");
    }
}

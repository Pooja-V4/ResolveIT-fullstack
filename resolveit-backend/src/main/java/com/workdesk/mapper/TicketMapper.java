package com.workdesk.mapper;

import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.dto.request.UpdateTicketRequest;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.dto.response.TicketStatusHistoryResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.Ticket;
import com.workdesk.entity.TicketAssignmentHistory;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.entity.TicketStatusHistory;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Ticket} and {@link TicketStatusHistory} entities to DTOs and
 * applies ticket creation/update DTO payloads.
 */
@Component
public class TicketMapper {

    private final EmployeeMapper employeeMapper;
    private final LookupMapper lookupMapper;

    public TicketMapper(EmployeeMapper employeeMapper, LookupMapper lookupMapper) {
        this.employeeMapper = employeeMapper;
        this.lookupMapper = lookupMapper;
    }

    public TicketResponse toResponse(Ticket ticket) {
        if (ticket == null) {
            return null;
        }
        return new TicketResponse(
                ticket.getTicketId(),
                ticket.getTitle(),
                ticket.getDescription(),
                employeeMapper.toSummary(ticket.getEmployee()),
                employeeMapper.toSummary(ticket.getAssignedToEmployee()),
                lookupMapper.toCategoryResponse(ticket.getCategory()),
                lookupMapper.toPriorityResponse(ticket.getPriority()),
                lookupMapper.toStatusResponse(ticket.getStatus()),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt()
        );
    }

    public Ticket toEntity(CreateTicketRequest request,
                           Employee creator,
                           TicketCategory category,
                           Priority priority,
                           TicketStatus initialStatus) {
        if (request == null) {
            return null;
        }
        Ticket ticket = new Ticket(request.title().trim(), request.description().trim());
        ticket.setEmployee(creator);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(initialStatus);
        return ticket;
    }

    public void updateEntity(UpdateTicketRequest request,
                             Ticket target,
                             TicketCategory category,
                             Priority priority) {
        if (request == null || target == null) {
            return;
        }
        target.setTitle(request.title().trim());
        target.setDescription(request.description().trim());
        target.setCategory(category);
        target.setPriority(priority);
    }

    public TicketStatusHistoryResponse toStatusHistoryResponse(TicketStatusHistory history) {
        if (history == null) {
            return null;
        }
        return new TicketStatusHistoryResponse(
                history.getHistoryId(),
                history.getTicket() != null ? history.getTicket().getTicketId() : null,
                lookupMapper.toStatusResponse(history.getPreviousStatus()),
                lookupMapper.toStatusResponse(history.getNewStatus()),
                employeeMapper.toSummary(history.getChangedByEmployee()),
                history.getChangedAt(),
                history.getRemarks()
        );
    }

    public TicketAssignmentHistoryResponse toAssignmentHistoryResponse(TicketAssignmentHistory history) {
        if (history == null) {
            return null;
        }
        return new TicketAssignmentHistoryResponse(
                history.getAssignmentHistoryId(),
                history.getTicket() != null ? history.getTicket().getTicketId() : null,
                employeeMapper.toSummary(history.getPreviousAgent()),
                employeeMapper.toSummary(history.getNewAgent()),
                employeeMapper.toSummary(history.getChangedByEmployee()),
                history.getChangedAt(),
                history.getRemarks()
        );
    }
}

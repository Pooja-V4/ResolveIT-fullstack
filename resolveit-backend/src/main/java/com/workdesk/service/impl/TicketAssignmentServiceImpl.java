package com.workdesk.service.impl;

import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.UnassignTicketRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Ticket;
import com.workdesk.entity.TicketAssignmentHistory;
import com.workdesk.enums.Role;
import com.workdesk.exception.BusinessRuleException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.TicketMapper;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.repository.TicketAssignmentHistoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.security.CurrentUserService;
import com.workdesk.service.TicketAssignmentService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/**
 * Implements administrative ticket assignment/unassignment with immutable
 * assignment audit history and agent workload queue retrieval.
 */
@Service
@Transactional(readOnly = true)
public class TicketAssignmentServiceImpl implements TicketAssignmentService {

    private static final String STATUS_CLOSED = "CLOSED";

    private final TicketRepository ticketRepository;
    private final EmployeeRepository employeeRepository;
    private final TicketAssignmentHistoryRepository assignmentHistoryRepository;
    private final TicketMapper ticketMapper;
    private final CurrentUserService currentUserService;

    public TicketAssignmentServiceImpl(TicketRepository ticketRepository,
                                       EmployeeRepository employeeRepository,
                                       TicketAssignmentHistoryRepository assignmentHistoryRepository,
                                       TicketMapper ticketMapper,
                                       CurrentUserService currentUserService) {
        this.ticketRepository = ticketRepository;
        this.employeeRepository = employeeRepository;
        this.assignmentHistoryRepository = assignmentHistoryRepository;
        this.ticketMapper = ticketMapper;
        this.currentUserService = currentUserService;
    }

    @Override
    @Transactional
    public TicketResponse assignTicket(Long ticketId, AssignTicketRequest request) {
        Employee admin = currentUserService.requireAdmin();
        Ticket ticket = findTicketWithDetailsOrThrow(ticketId);

        if (STATUS_CLOSED.equalsIgnoreCase(ticket.getStatus().getStatusName())) {
            throw new BusinessRuleException("Closed tickets cannot be assigned. Reopen the ticket first.");
        }

        Employee targetAgent = employeeRepository.findById(request.agentId())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + request.agentId()));

        if (targetAgent.getRole() != Role.SUPPORT_AGENT) {
            throw new BusinessRuleException("Tickets can only be assigned to employees with the SUPPORT_AGENT role");
        }
        if (!Boolean.TRUE.equals(targetAgent.getActive())) {
            throw new BusinessRuleException("Cannot assign ticket to a deactivated support agent");
        }

        Employee previousAgent = ticket.getAssignedToEmployee();
        if (previousAgent != null && previousAgent.getEmployeeId().equals(targetAgent.getEmployeeId())) {
            throw new BusinessRuleException("Ticket is already assigned to support agent '" + targetAgent.getName() + "'");
        }

        ticket.setAssignedToEmployee(targetAgent);
        Ticket savedTicket = ticketRepository.save(ticket);

        String defaultRemarks = previousAgent == null
                ? "Assigned to " + targetAgent.getName()
                : "Reassigned from " + previousAgent.getName() + " to " + targetAgent.getName();
        String remarks = normalizeRemarks(request.remarks(), defaultRemarks);

        TicketAssignmentHistory historyEntry = new TicketAssignmentHistory(
                savedTicket,
                previousAgent,
                targetAgent,
                admin,
                remarks
        );
        assignmentHistoryRepository.save(historyEntry);

        return ticketMapper.toResponse(savedTicket);
    }

    @Override
    @Transactional
    public TicketResponse unassignTicket(Long ticketId, UnassignTicketRequest request) {
        Employee admin = currentUserService.requireAdmin();
        Ticket ticket = findTicketWithDetailsOrThrow(ticketId);

        if (STATUS_CLOSED.equals(ticket.getStatus().getStatusName().toUpperCase(Locale.ROOT))) {
            throw new BusinessRuleException("Closed tickets cannot be unassigned. Reopen the ticket first.");
        }

        Employee previousAgent = ticket.getAssignedToEmployee();
        if (previousAgent == null) {
            throw new BusinessRuleException("Ticket is already unassigned");
        }

        ticket.setAssignedToEmployee(null);
        Ticket savedTicket = ticketRepository.save(ticket);

        String remarks = normalizeRemarks(
                request != null ? request.remarks() : null,
                "Unassigned from " + previousAgent.getName()
        );

        TicketAssignmentHistory historyEntry = new TicketAssignmentHistory(
                savedTicket,
                previousAgent,
                null,
                admin,
                remarks
        );
        assignmentHistoryRepository.save(historyEntry);

        return ticketMapper.toResponse(savedTicket);
    }

    @Override
    public PagedResponse<TicketResponse> getAssignedTicketsForCurrentAgent(int page, int size) {
        Employee currentAgent = currentUserService.requireRole(Role.SUPPORT_AGENT, Role.ADMIN);
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "ticketId"))
        );

        Page<TicketResponse> mappedPage = ticketRepository
                .findByAssignedToEmployeeEmployeeId(currentAgent.getEmployeeId(), pageable)
                .map(ticketMapper::toResponse);
        return PagedResponse.from(mappedPage);
    }

    @Override
    public List<TicketAssignmentHistoryResponse> getTicketAssignmentHistory(Long ticketId) {
        Employee current = currentUserService.getCurrentEmployee();
        Ticket ticket = findTicketWithDetailsOrThrow(ticketId);

        TicketAccessValidator.verifyReadAccess(current, ticket);

        return assignmentHistoryRepository
                .findByTicketTicketIdOrderByChangedAtAscAssignmentHistoryIdAsc(ticketId)
                .stream()
                .map(ticketMapper::toAssignmentHistoryResponse)
                .toList();
    }

    private Ticket findTicketWithDetailsOrThrow(Long ticketId) {
        return ticketRepository.findWithDetailsByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
    }

    private String normalizeRemarks(String rawRemarks, String fallback) {
        return (rawRemarks == null || rawRemarks.isBlank()) ? fallback : rawRemarks.trim();
    }
}

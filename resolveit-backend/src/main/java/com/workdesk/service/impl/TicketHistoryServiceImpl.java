package com.workdesk.service.impl;

import com.workdesk.dto.response.TicketStatusHistoryResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Ticket;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.TicketMapper;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusHistoryRepository;
import com.workdesk.security.CurrentUserService;
import com.workdesk.service.TicketHistoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Implements role-scoped retrieval of immutable ticket status transition history.
 */
@Service
@Transactional(readOnly = true)
public class TicketHistoryServiceImpl implements TicketHistoryService {

    private final TicketRepository ticketRepository;
    private final TicketStatusHistoryRepository statusHistoryRepository;
    private final TicketMapper ticketMapper;
    private final CurrentUserService currentUserService;

    public TicketHistoryServiceImpl(TicketRepository ticketRepository,
                                    TicketStatusHistoryRepository statusHistoryRepository,
                                    TicketMapper ticketMapper,
                                    CurrentUserService currentUserService) {
        this.ticketRepository = ticketRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.ticketMapper = ticketMapper;
        this.currentUserService = currentUserService;
    }

    @Override
    public List<TicketStatusHistoryResponse> getTicketStatusHistory(Long ticketId) {
        Employee current = currentUserService.getCurrentEmployee();
        Ticket ticket = ticketRepository.findWithDetailsByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));

        TicketAccessValidator.verifyReadAccess(current, ticket);

        return statusHistoryRepository.findByTicketTicketIdOrderByChangedAtAscHistoryIdAsc(ticketId)
                .stream()
                .map(ticketMapper::toStatusHistoryResponse)
                .toList();
    }
}

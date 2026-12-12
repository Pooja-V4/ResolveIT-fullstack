package com.workdesk.service.impl;

import com.workdesk.dto.response.TicketStatusHistoryResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.Ticket;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.entity.TicketStatusHistory;
import com.workdesk.enums.Role;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.EmployeeMapper;
import com.workdesk.mapper.LookupMapper;
import com.workdesk.mapper.TicketMapper;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusHistoryRepository;
import com.workdesk.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketHistoryServiceImplTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketStatusHistoryRepository statusHistoryRepository;

    @Mock
    private CurrentUserService currentUserService;

    private TicketHistoryServiceImpl ticketHistoryService;

    private Employee creator;
    private Employee otherEmployee;
    private Employee assignedAgent;
    private Employee admin;
    private Ticket ticket;
    private TicketStatus openStatus;
    private TicketStatus inProgressStatus;

    @BeforeEach
    void setUp() {
        TicketMapper ticketMapper = new TicketMapper(new EmployeeMapper(), new LookupMapper());
        ticketHistoryService = new TicketHistoryServiceImpl(
                ticketRepository,
                statusHistoryRepository,
                ticketMapper,
                currentUserService
        );

        creator = buildEmployee(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE);
        otherEmployee = buildEmployee(11L, "Rohan Verma", "rohan@workdesk.com", Role.EMPLOYEE);
        assignedAgent = buildEmployee(20L, "Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT);
        admin = buildEmployee(1L, "Aarav Sharma", "aarav@workdesk.com", Role.ADMIN);

        openStatus = new TicketStatus("OPEN");
        openStatus.setStatusId(1L);
        inProgressStatus = new TicketStatus("IN_PROGRESS");
        inProgressStatus.setStatusId(2L);

        TicketCategory category = new TicketCategory("NETWORK");
        category.setCategoryId(3L);
        Priority priority = new Priority("HIGH");
        priority.setPriorityId(3L);

        ticket = new Ticket("VPN disconnects", "Drops every 10 minutes");
        ticket.setTicketId(101L);
        ticket.setEmployee(creator);
        ticket.setAssignedToEmployee(assignedAgent);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(inProgressStatus);
    }

    @Test
    void getTicketStatusHistory_shouldReturnChronologicalHistoryForPermittedUsers() {
        TicketStatusHistory h1 = new TicketStatusHistory(ticket, null, openStatus, creator, "Ticket created");
        h1.setHistoryId(1L);
        h1.setChangedAt(LocalDateTime.of(2026, 12, 12, 16, 0));

        TicketStatusHistory h2 = new TicketStatusHistory(ticket, openStatus, inProgressStatus, assignedAgent, "Work has started");
        h2.setHistoryId(2L);
        h2.setChangedAt(LocalDateTime.of(2026, 12, 12, 16, 15));

        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(statusHistoryRepository.findByTicketTicketIdOrderByChangedAtAscHistoryIdAsc(101L))
                .thenReturn(List.of(h1, h2));

        when(currentUserService.getCurrentEmployee()).thenReturn(creator);
        List<TicketStatusHistoryResponse> creatorView = ticketHistoryService.getTicketStatusHistory(101L);
        assertThat(creatorView).hasSize(2);
        assertThat(creatorView.get(0).previousStatus()).isNull();
        assertThat(creatorView.get(0).newStatus().statusName()).isEqualTo("OPEN");
        assertThat(creatorView.get(1).previousStatus().statusName()).isEqualTo("OPEN");
        assertThat(creatorView.get(1).newStatus().statusName()).isEqualTo("IN_PROGRESS");

        when(currentUserService.getCurrentEmployee()).thenReturn(assignedAgent);
        assertThat(ticketHistoryService.getTicketStatusHistory(101L)).hasSize(2);

        when(currentUserService.getCurrentEmployee()).thenReturn(admin);
        assertThat(ticketHistoryService.getTicketStatusHistory(101L)).hasSize(2);
    }

    @Test
    void getTicketStatusHistory_shouldRejectUnauthorizedUserAndMissingTicket() {
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(currentUserService.getCurrentEmployee()).thenReturn(otherEmployee);

        assertThatThrownBy(() -> ticketHistoryService.getTicketStatusHistory(101L))
                .isInstanceOf(ForbiddenException.class);

        when(ticketRepository.findWithDetailsByTicketId(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> ticketHistoryService.getTicketStatusHistory(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Employee buildEmployee(Long id, String name, String email, Role role) {
        Employee employee = new Employee(name, email, role, true);
        employee.setEmployeeId(id);
        return employee;
    }
}

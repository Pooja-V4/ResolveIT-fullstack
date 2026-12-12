package com.workdesk.service.impl;

import com.workdesk.dto.request.AssignTicketRequest;
import com.workdesk.dto.request.UnassignTicketRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketAssignmentHistoryResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.Ticket;
import com.workdesk.entity.TicketAssignmentHistory;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.enums.Role;
import com.workdesk.exception.BusinessRuleException;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.EmployeeMapper;
import com.workdesk.mapper.LookupMapper;
import com.workdesk.mapper.TicketMapper;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.repository.TicketAssignmentHistoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketAssignmentServiceImplTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private TicketAssignmentHistoryRepository assignmentHistoryRepository;

    @Mock
    private CurrentUserService currentUserService;

    private TicketAssignmentServiceImpl assignmentService;

    private Employee admin;
    private Employee employeeRequester;
    private Employee activeAgent;
    private Employee secondAgent;
    private Employee inactiveAgent;
    private TicketCategory category;
    private Priority priority;
    private TicketStatus openStatus;
    private TicketStatus closedStatus;

    @BeforeEach
    void setUp() {
        TicketMapper ticketMapper = new TicketMapper(new EmployeeMapper(), new LookupMapper());
        assignmentService = new TicketAssignmentServiceImpl(
                ticketRepository,
                employeeRepository,
                assignmentHistoryRepository,
                ticketMapper,
                currentUserService
        );

        admin = buildEmployee(1L, "Aarav Sharma", "aarav@workdesk.com", Role.ADMIN, true);
        employeeRequester = buildEmployee(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE, true);
        activeAgent = buildEmployee(20L, "Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT, true);
        secondAgent = buildEmployee(21L, "Karan Mehta", "karan@workdesk.com", Role.SUPPORT_AGENT, true);
        inactiveAgent = buildEmployee(22L, "Vikram Rao", "vikram@workdesk.com", Role.SUPPORT_AGENT, false);

        category = new TicketCategory("NETWORK");
        category.setCategoryId(3L);
        priority = new Priority("HIGH");
        priority.setPriorityId(3L);
        openStatus = new TicketStatus("OPEN");
        openStatus.setStatusId(1L);
        closedStatus = new TicketStatus("CLOSED");
        closedStatus.setStatusId(4L);
    }

    @Test
    void assignTicket_shouldAssignActiveSupportAgentAndRecordInitialAssignmentHistory() {
        Ticket ticket = buildTicket(101L, employeeRequester, null, openStatus);
        AssignTicketRequest request = new AssignTicketRequest(20L, "  Routing to network specialist ");

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(employeeRepository.findById(20L)).thenReturn(Optional.of(activeAgent));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse response = assignmentService.assignTicket(101L, request);

        assertThat(response.assignedTo()).isNotNull();
        assertThat(response.assignedTo().employeeId()).isEqualTo(20L);

        ArgumentCaptor<TicketAssignmentHistory> captor = ArgumentCaptor.forClass(TicketAssignmentHistory.class);
        verify(assignmentHistoryRepository).save(captor.capture());

        TicketAssignmentHistory savedHistory = captor.getValue();
        assertThat(savedHistory.getTicket()).isEqualTo(ticket);
        assertThat(savedHistory.getPreviousAgent()).isNull();
        assertThat(savedHistory.getNewAgent()).isEqualTo(activeAgent);
        assertThat(savedHistory.getChangedByEmployee()).isEqualTo(admin);
        assertThat(savedHistory.getRemarks()).isEqualTo("Routing to network specialist");
    }

    @Test
    void assignTicket_shouldRecordPreviousAndNewAgentOnReassignment() {
        Ticket ticket = buildTicket(101L, employeeRequester, activeAgent, openStatus);
        AssignTicketRequest request = new AssignTicketRequest(21L, null);

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(employeeRepository.findById(21L)).thenReturn(Optional.of(secondAgent));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse response = assignmentService.assignTicket(101L, request);

        assertThat(response.assignedTo().employeeId()).isEqualTo(21L);

        ArgumentCaptor<TicketAssignmentHistory> captor = ArgumentCaptor.forClass(TicketAssignmentHistory.class);
        verify(assignmentHistoryRepository).save(captor.capture());

        TicketAssignmentHistory savedHistory = captor.getValue();
        assertThat(savedHistory.getPreviousAgent()).isEqualTo(activeAgent);
        assertThat(savedHistory.getNewAgent()).isEqualTo(secondAgent);
        assertThat(savedHistory.getRemarks()).isEqualTo("Reassigned from Priya Nair to Karan Mehta");
    }

    @Test
    void assignTicket_shouldRejectNonAdminNonAgentInactiveAgentClosedTicketAndSameAgent() {
        when(currentUserService.requireAdmin()).thenThrow(new ForbiddenException("Admin required"));
        assertThatThrownBy(() -> assignmentService.assignTicket(101L, new AssignTicketRequest(20L, null)))
                .isInstanceOf(ForbiddenException.class);

        doReturn(admin).when(currentUserService).requireAdmin();

        Ticket closedTicket = buildTicket(102L, employeeRequester, null, closedStatus);
        when(ticketRepository.findWithDetailsByTicketId(102L)).thenReturn(Optional.of(closedTicket));
        assertThatThrownBy(() -> assignmentService.assignTicket(102L, new AssignTicketRequest(20L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Closed tickets cannot be assigned");

        Ticket openTicket = buildTicket(101L, employeeRequester, activeAgent, openStatus);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(openTicket));

        when(employeeRepository.findById(10L)).thenReturn(Optional.of(employeeRequester));
        assertThatThrownBy(() -> assignmentService.assignTicket(101L, new AssignTicketRequest(10L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("SUPPORT_AGENT");

        when(employeeRepository.findById(22L)).thenReturn(Optional.of(inactiveAgent));
        assertThatThrownBy(() -> assignmentService.assignTicket(101L, new AssignTicketRequest(22L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("deactivated");

        when(employeeRepository.findById(20L)).thenReturn(Optional.of(activeAgent));
        assertThatThrownBy(() -> assignmentService.assignTicket(101L, new AssignTicketRequest(20L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already assigned");

        verify(assignmentHistoryRepository, never()).save(any());
    }

    @Test
    void unassignTicket_shouldClearAssigneeAndRecordHistory() {
        Ticket ticket = buildTicket(101L, employeeRequester, activeAgent, openStatus);

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse response = assignmentService.unassignTicket(101L, new UnassignTicketRequest("Shift ended"));

        assertThat(response.assignedTo()).isNull();

        ArgumentCaptor<TicketAssignmentHistory> captor = ArgumentCaptor.forClass(TicketAssignmentHistory.class);
        verify(assignmentHistoryRepository).save(captor.capture());

        TicketAssignmentHistory savedHistory = captor.getValue();
        assertThat(savedHistory.getPreviousAgent()).isEqualTo(activeAgent);
        assertThat(savedHistory.getNewAgent()).isNull();
        assertThat(savedHistory.getChangedByEmployee()).isEqualTo(admin);
        assertThat(savedHistory.getRemarks()).isEqualTo("Shift ended");
    }

    @Test
    void unassignTicket_shouldRejectAlreadyUnassignedTicket() {
        Ticket unassignedTicket = buildTicket(101L, employeeRequester, null, openStatus);

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(unassignedTicket));

        assertThatThrownBy(() -> assignmentService.unassignTicket(101L, null))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already unassigned");

        verify(assignmentHistoryRepository, never()).save(any());
    }

    @Test
    void getAssignedTicketsForCurrentAgent_shouldReturnPagedAssignedTickets() {
        Ticket assigned = buildTicket(101L, employeeRequester, activeAgent, openStatus);
        Page<Ticket> page = new PageImpl<>(List.of(assigned));

        when(currentUserService.requireRole(Role.SUPPORT_AGENT, Role.ADMIN)).thenReturn(activeAgent);
        when(ticketRepository.findByAssignedToEmployeeEmployeeId(eq(20L), any(Pageable.class))).thenReturn(page);

        PagedResponse<TicketResponse> result = assignmentService.getAssignedTicketsForCurrentAgent(0, 10);

        assertThat(result.content()).hasSize(1);
        assertThat(result.content().get(0).ticketId()).isEqualTo(101L);
    }

    @Test
    void getTicketAssignmentHistory_shouldReturnHistoryForAuthorizedUsersAndRejectOthers() {
        Ticket ticket = buildTicket(101L, employeeRequester, activeAgent, openStatus);
        TicketAssignmentHistory entry = new TicketAssignmentHistory(
                ticket, null, activeAgent, admin, "Assigned to Priya Nair");
        entry.setAssignmentHistoryId(1L);
        entry.setChangedAt(LocalDateTime.of(2026, 12, 12, 16, 10));

        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(assignmentHistoryRepository.findByTicketTicketIdOrderByChangedAtAscAssignmentHistoryIdAsc(101L))
                .thenReturn(List.of(entry));

        when(currentUserService.getCurrentEmployee()).thenReturn(admin);
        List<TicketAssignmentHistoryResponse> history = assignmentService.getTicketAssignmentHistory(101L);
        assertThat(history).hasSize(1);
        assertThat(history.get(0).newAgent().employeeId()).isEqualTo(20L);
        assertThat(history.get(0).previousAgent()).isNull();

        when(currentUserService.getCurrentEmployee()).thenReturn(secondAgent);
        assertThatThrownBy(() -> assignmentService.getTicketAssignmentHistory(101L))
                .isInstanceOf(ForbiddenException.class);

        when(ticketRepository.findWithDetailsByTicketId(999L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> assignmentService.getTicketAssignmentHistory(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    private Employee buildEmployee(Long id, String name, String email, Role role, boolean active) {
        Employee employee = new Employee(name, email, role, active);
        employee.setEmployeeId(id);
        return employee;
    }

    private Ticket buildTicket(Long id, Employee creator, Employee assignee, TicketStatus status) {
        Ticket ticket = new Ticket("VPN issue", "Drops constantly");
        ticket.setTicketId(id);
        ticket.setEmployee(creator);
        ticket.setAssignedToEmployee(assignee);
        ticket.setCategory(category);
        ticket.setPriority(priority);
        ticket.setStatus(status);
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 16, 0);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        return ticket;
    }
}

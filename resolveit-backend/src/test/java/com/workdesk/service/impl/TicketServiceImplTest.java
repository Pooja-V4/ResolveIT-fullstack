package com.workdesk.service.impl;

import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.dto.request.TicketFilterCriteria;
import com.workdesk.dto.request.UpdateTicketRequest;
import com.workdesk.dto.request.UpdateTicketStatusRequest;
import com.workdesk.dto.response.CategoryResponse;
import com.workdesk.dto.response.EmployeeSummaryResponse;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.PriorityResponse;
import com.workdesk.dto.response.TicketResponse;
import com.workdesk.dto.response.TicketStatusResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.Ticket;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.entity.TicketStatusHistory;
import com.workdesk.enums.Role;
import com.workdesk.exception.BusinessRuleException;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.InvalidStatusTransitionException;
import com.workdesk.exception.ResourceConflictException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.EmployeeMapper;
import com.workdesk.mapper.LookupMapper;
import com.workdesk.mapper.TicketMapper;
import com.workdesk.repository.PriorityRepository;
import com.workdesk.repository.TicketAssignmentHistoryRepository;
import com.workdesk.repository.TicketCategoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusHistoryRepository;
import com.workdesk.repository.TicketStatusRepository;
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
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceImplTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private PriorityRepository priorityRepository;

    @Mock
    private TicketStatusRepository statusRepository;

    @Mock
    private TicketStatusHistoryRepository statusHistoryRepository;

    @Mock
    private TicketAssignmentHistoryRepository assignmentHistoryRepository;

    @Mock
    private CurrentUserService currentUserService;

    private TicketServiceImpl ticketService;

    private Employee employeeUser;
    private Employee otherEmployee;
    private Employee supportAgent;
    private Employee otherSupportAgent;
    private Employee adminUser;
    private TicketCategory networkCategory;
    private TicketCategory hardwareCategory;
    private Priority highPriority;
    private Priority lowPriority;
    private TicketStatus openStatus;
    private TicketStatus inProgressStatus;
    private TicketStatus resolvedStatus;
    private TicketStatus closedStatus;

    @BeforeEach
    void setUp() {
        TicketMapper ticketMapper = new TicketMapper(new EmployeeMapper(), new LookupMapper());
        ticketService = new TicketServiceImpl(
                ticketRepository,
                categoryRepository,
                priorityRepository,
                statusRepository,
                statusHistoryRepository,
                assignmentHistoryRepository,
                ticketMapper,
                currentUserService
        );

        employeeUser = buildEmployee(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE);
        otherEmployee = buildEmployee(11L, "Rohan Verma", "rohan@workdesk.com", Role.EMPLOYEE);
        supportAgent = buildEmployee(20L, "Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT);
        otherSupportAgent = buildEmployee(21L, "Karan Mehta", "karan@workdesk.com", Role.SUPPORT_AGENT);
        adminUser = buildEmployee(1L, "Aarav Sharma", "aarav@workdesk.com", Role.ADMIN);

        networkCategory = new TicketCategory("NETWORK");
        networkCategory.setCategoryId(3L);
        hardwareCategory = new TicketCategory("HARDWARE");
        hardwareCategory.setCategoryId(1L);

        highPriority = new Priority("HIGH");
        highPriority.setPriorityId(3L);
        lowPriority = new Priority("LOW");
        lowPriority.setPriorityId(1L);

        openStatus = buildStatus(1L, "OPEN");
        inProgressStatus = buildStatus(2L, "IN_PROGRESS");
        resolvedStatus = buildStatus(3L, "RESOLVED");
        closedStatus = buildStatus(4L, "CLOSED");
    }

    @Test
    void createTicket_shouldPersistTicketWithOpenStatusAndInitialHistory() {
        CreateTicketRequest request = new CreateTicketRequest(
                "  VPN disconnects frequently  ",
                "  Drops every 10 minutes on floor 3  ",
                3L,
                3L
        );

        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(networkCategory));
        when(priorityRepository.findById(3L)).thenReturn(Optional.of(highPriority));
        when(statusRepository.findByStatusNameIgnoreCase("OPEN")).thenReturn(Optional.of(openStatus));
        when(ticketRepository.save(any(Ticket.class))).thenAnswer(invocation -> {
            Ticket t = invocation.getArgument(0);
            t.setTicketId(101L);
            LocalDateTime now = LocalDateTime.of(2026, 12, 12, 16, 0);
            t.setCreatedAt(now);
            t.setUpdatedAt(now);
            return t;
        });

        TicketResponse response = ticketService.createTicket(request);

        assertThat(response.ticketId()).isEqualTo(101L);
        assertThat(response.title()).isEqualTo("VPN disconnects frequently");
        assertThat(response.description()).isEqualTo("Drops every 10 minutes on floor 3");
        assertThat(response.createdBy()).isEqualTo(
                new EmployeeSummaryResponse(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE));
        assertThat(response.assignedTo()).isNull();
        assertThat(response.category()).isEqualTo(new CategoryResponse(3L, "NETWORK"));
        assertThat(response.priority()).isEqualTo(new PriorityResponse(3L, "HIGH"));
        assertThat(response.status()).isEqualTo(new TicketStatusResponse(1L, "OPEN"));

        ArgumentCaptor<TicketStatusHistory> historyCaptor = ArgumentCaptor.forClass(TicketStatusHistory.class);
        verify(statusHistoryRepository).save(historyCaptor.capture());

        TicketStatusHistory savedHistory = historyCaptor.getValue();
        assertThat(savedHistory.getTicket().getTicketId()).isEqualTo(101L);
        assertThat(savedHistory.getPreviousStatus()).isNull();
        assertThat(savedHistory.getNewStatus()).isEqualTo(openStatus);
        assertThat(savedHistory.getChangedByEmployee()).isEqualTo(employeeUser);
        assertThat(savedHistory.getRemarks()).isEqualTo("Ticket created");
    }

    @Test
    void createTicket_shouldThrowNotFoundWhenCategoryMissing() {
        CreateTicketRequest request = new CreateTicketRequest("Title", "Desc", 99L, 3L);
        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.createTicket(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Category not found");

        verify(ticketRepository, never()).save(any());
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void createTicket_shouldThrowNotFoundWhenPriorityMissing() {
        CreateTicketRequest request = new CreateTicketRequest("Title", "Desc", 3L, 99L);
        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        when(categoryRepository.findById(3L)).thenReturn(Optional.of(networkCategory));
        when(priorityRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> ticketService.createTicket(request))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Priority not found");

        verify(ticketRepository, never()).save(any());
        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void getTicketById_shouldAllowCreatorEmployeeAndRejectOtherEmployee() {
        Ticket ticket = buildTicket(101L, employeeUser, null, openStatus);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));

        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        TicketResponse ownResponse = ticketService.getTicketById(101L);
        assertThat(ownResponse.ticketId()).isEqualTo(101L);

        when(currentUserService.getCurrentEmployee()).thenReturn(otherEmployee);
        assertThatThrownBy(() -> ticketService.getTicketById(101L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getTicketById_shouldAllowAssignedSupportAgentAndRejectUnassignedAgent() {
        Ticket assignedTicket = buildTicket(102L, employeeUser, supportAgent, openStatus);
        when(ticketRepository.findWithDetailsByTicketId(102L)).thenReturn(Optional.of(assignedTicket));
        when(currentUserService.getCurrentEmployee()).thenReturn(supportAgent);

        TicketResponse response = ticketService.getTicketById(102L);
        assertThat(response.ticketId()).isEqualTo(102L);

        Ticket unassignedTicket = buildTicket(103L, employeeUser, null, openStatus);
        when(ticketRepository.findWithDetailsByTicketId(103L)).thenReturn(Optional.of(unassignedTicket));

        assertThatThrownBy(() -> ticketService.getTicketById(103L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getTicketById_shouldAllowAdminToViewAnyTicket() {
        Ticket ticket = buildTicket(104L, employeeUser, null, openStatus);
        when(ticketRepository.findWithDetailsByTicketId(104L)).thenReturn(Optional.of(ticket));
        when(currentUserService.getCurrentEmployee()).thenReturn(adminUser);

        TicketResponse response = ticketService.getTicketById(104L);
        assertThat(response.ticketId()).isEqualTo(104L);
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTickets_shouldClampPaginationAndApplyDescendingCreatedAtAndIdSort() {
        Ticket ticket = buildTicket(105L, employeeUser, null, openStatus);
        Page<Ticket> pageResult = new PageImpl<>(List.of(ticket));

        when(currentUserService.getCurrentEmployee()).thenReturn(adminUser);
        when(ticketRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(pageResult);

        PagedResponse<TicketResponse> response = ticketService.getTickets(-3, 500);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(ticketRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable usedPageable = pageableCaptor.getValue();
        assertThat(usedPageable.getPageNumber()).isZero();
        assertThat(usedPageable.getPageSize()).isEqualTo(100);
        assertThat(usedPageable.getSort()).isEqualTo(
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "ticketId")));
        assertThat(response.content()).hasSize(1);
        assertThat(response.content().get(0).ticketId()).isEqualTo(105L);
    }

    @Test
    void updateTicket_shouldAllowCreatorToUpdateOpenTicket() {
        Ticket ticket = buildTicket(101L, employeeUser, null, openStatus);
        UpdateTicketRequest request = new UpdateTicketRequest("Updated title", "Updated desc", 1L, 1L);

        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(hardwareCategory));
        when(priorityRepository.findById(1L)).thenReturn(Optional.of(lowPriority));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse response = ticketService.updateTicket(101L, request);

        assertThat(response.title()).isEqualTo("Updated title");
        assertThat(response.description()).isEqualTo("Updated desc");
        assertThat(response.category()).isEqualTo(new CategoryResponse(1L, "HARDWARE"));
        assertThat(response.priority()).isEqualTo(new PriorityResponse(1L, "LOW"));
    }

    @Test
    void updateTicket_shouldRejectCreatorWhenTicketIsInProgress() {
        Ticket ticket = buildTicket(101L, employeeUser, supportAgent, inProgressStatus);
        UpdateTicketRequest request = new UpdateTicketRequest("Updated title", "Updated desc", 1L, 1L);

        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));

        assertThatThrownBy(() -> ticketService.updateTicket(101L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Only OPEN tickets");

        verify(ticketRepository, never()).save(any());
    }

    @Test
    void updateTicket_shouldRejectNonCreatorEmployeeAndClosedTicketsForAdmin() {
        Ticket inProgressTicket = buildTicket(101L, employeeUser, supportAgent, inProgressStatus);
        UpdateTicketRequest request = new UpdateTicketRequest("Updated title", "Updated desc", 1L, 1L);

        when(currentUserService.getCurrentEmployee()).thenReturn(otherEmployee);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(inProgressTicket));

        assertThatThrownBy(() -> ticketService.updateTicket(101L, request))
                .isInstanceOf(ForbiddenException.class);

        Ticket closedTicket = buildTicket(102L, employeeUser, supportAgent, closedStatus);
        when(currentUserService.getCurrentEmployee()).thenReturn(adminUser);
        when(ticketRepository.findWithDetailsByTicketId(102L)).thenReturn(Optional.of(closedTicket));

        assertThatThrownBy(() -> ticketService.updateTicket(102L, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Closed tickets cannot be edited");
    }

    @Test
    void deleteTicket_shouldBlockDeletionWhenStatusHistoryExists() {
        Ticket ticket = buildTicket(101L, employeeUser, null, openStatus);

        when(currentUserService.requireAdmin()).thenReturn(adminUser);
        when(ticketRepository.findById(101L)).thenReturn(Optional.of(ticket));
        when(statusHistoryRepository.existsByTicketTicketId(101L)).thenReturn(true);

        assertThatThrownBy(() -> ticketService.deleteTicket(101L))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("immutable audit history");

        verify(ticketRepository, never()).delete(any(Ticket.class));
    }

    @Test
    void deleteTicket_shouldDeleteWhenAdminAndNoHistoryAndRejectNonAdmin() {
        Ticket ticket = buildTicket(106L, employeeUser, null, openStatus);

        when(currentUserService.requireAdmin()).thenReturn(adminUser);
        when(ticketRepository.findById(106L)).thenReturn(Optional.of(ticket));
        when(statusHistoryRepository.existsByTicketTicketId(106L)).thenReturn(false);
        when(assignmentHistoryRepository.existsByTicketTicketId(106L)).thenReturn(false);

        ticketService.deleteTicket(106L);
        verify(ticketRepository).delete(ticket);

        doThrow(new ForbiddenException("Admin required")).when(currentUserService).requireAdmin();
        assertThatThrownBy(() -> ticketService.deleteTicket(106L))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void updateTicketStatus_shouldTransitionAssignedAgentAndAppendHistory() {
        Ticket ticket = buildTicket(101L, employeeUser, supportAgent, openStatus);
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(2L, "  Work has started  ");

        when(currentUserService.getCurrentEmployee()).thenReturn(supportAgent);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));
        when(statusRepository.findById(2L)).thenReturn(Optional.of(inProgressStatus));
        when(ticketRepository.save(ticket)).thenReturn(ticket);

        TicketResponse response = ticketService.updateTicketStatus(101L, request);

        assertThat(response.status()).isEqualTo(new TicketStatusResponse(2L, "IN_PROGRESS"));

        ArgumentCaptor<TicketStatusHistory> historyCaptor = ArgumentCaptor.forClass(TicketStatusHistory.class);
        verify(statusHistoryRepository).save(historyCaptor.capture());

        TicketStatusHistory savedHistory = historyCaptor.getValue();
        assertThat(savedHistory.getPreviousStatus()).isEqualTo(openStatus);
        assertThat(savedHistory.getNewStatus()).isEqualTo(inProgressStatus);
        assertThat(savedHistory.getChangedByEmployee()).isEqualTo(supportAgent);
        assertThat(savedHistory.getRemarks()).isEqualTo("Work has started");
    }

    @Test
    void updateTicketStatus_shouldRejectEmployeesAndUnassignedSupportAgents() {
        Ticket ticket = buildTicket(101L, employeeUser, supportAgent, openStatus);
        UpdateTicketStatusRequest request = new UpdateTicketStatusRequest(2L, "Starting");

        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));

        when(currentUserService.getCurrentEmployee()).thenReturn(employeeUser);
        assertThatThrownBy(() -> ticketService.updateTicketStatus(101L, request))
                .isInstanceOf(ForbiddenException.class);

        when(currentUserService.getCurrentEmployee()).thenReturn(otherSupportAgent);
        assertThatThrownBy(() -> ticketService.updateTicketStatus(101L, request))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("assigned to them");

        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void updateTicketStatus_shouldRejectSameStatusAndInvalidTransitions() {
        Ticket ticket = buildTicket(101L, employeeUser, supportAgent, openStatus);

        when(currentUserService.getCurrentEmployee()).thenReturn(supportAgent);
        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(ticket));

        when(statusRepository.findById(1L)).thenReturn(Optional.of(openStatus));
        assertThatThrownBy(() -> ticketService.updateTicketStatus(101L, new UpdateTicketStatusRequest(1L, "Noop")))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("already in status");

        when(statusRepository.findById(3L)).thenReturn(Optional.of(resolvedStatus));
        assertThatThrownBy(() -> ticketService.updateTicketStatus(101L, new UpdateTicketStatusRequest(3L, "Skip")))
                .isInstanceOf(InvalidStatusTransitionException.class)
                .hasMessageContaining("Invalid status transition");

        verify(statusHistoryRepository, never()).save(any());
    }

    @Test
    void updateTicketStatus_shouldAllowAdminReopenAndRejectAgentReopen() {
        Ticket closedTicket = buildTicket(101L, employeeUser, supportAgent, closedStatus);
        UpdateTicketStatusRequest reopenRequest = new UpdateTicketStatusRequest(1L, null);

        when(ticketRepository.findWithDetailsByTicketId(101L)).thenReturn(Optional.of(closedTicket));
        when(statusRepository.findById(1L)).thenReturn(Optional.of(openStatus));

        when(currentUserService.getCurrentEmployee()).thenReturn(supportAgent);
        assertThatThrownBy(() -> ticketService.updateTicketStatus(101L, reopenRequest))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("Only administrators can reopen");

        when(currentUserService.getCurrentEmployee()).thenReturn(adminUser);
        when(ticketRepository.save(closedTicket)).thenReturn(closedTicket);

        TicketResponse reopened = ticketService.updateTicketStatus(101L, reopenRequest);
        assertThat(reopened.status()).isEqualTo(new TicketStatusResponse(1L, "OPEN"));

        ArgumentCaptor<TicketStatusHistory> historyCaptor = ArgumentCaptor.forClass(TicketStatusHistory.class);
        verify(statusHistoryRepository).save(historyCaptor.capture());
        assertThat(historyCaptor.getValue().getRemarks()).isEqualTo("Status changed from CLOSED to OPEN");
    }

    @Test
    @SuppressWarnings("unchecked")
    void getTickets_withFilterCriteria_shouldValidateAndMapAllowedSortFields() {
        Ticket ticket = buildTicket(108L, employeeUser, supportAgent, openStatus);
        Page<Ticket> pageResult = new PageImpl<>(List.of(ticket));

        when(currentUserService.getCurrentEmployee()).thenReturn(adminUser);
        when(ticketRepository.findAll(any(Specification.class), any(Pageable.class))).thenReturn(pageResult);

        TicketFilterCriteria criteria = new TicketFilterCriteria(
                "vpn",
                "OPEN",
                "HIGH",
                "NETWORK",
                10L,
                20L,
                "2026-12-01",
                "2026-12-12",
                "priority",
                "ASC",
                1,
                25
        );

        PagedResponse<TicketResponse> result = ticketService.getTickets(criteria);

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(ticketRepository).findAll(any(Specification.class), pageableCaptor.capture());

        Pageable usedPageable = pageableCaptor.getValue();
        assertThat(usedPageable.getPageNumber()).isEqualTo(1);
        assertThat(usedPageable.getPageSize()).isEqualTo(25);
        assertThat(usedPageable.getSort()).isEqualTo(
                Sort.by(Sort.Direction.ASC, "priority.priorityName")
                        .and(Sort.by(Sort.Direction.ASC, "ticketId")));
        assertThat(result.content()).hasSize(1);
    }

    @Test
    void getTickets_withFilterCriteria_shouldRejectInvalidSortOrDates() {
        when(currentUserService.getCurrentEmployee()).thenReturn(adminUser);

        TicketFilterCriteria invalidSortBy = new TicketFilterCriteria(
                null, null, null, null, null, null, null, null, "passwordHash", "DESC", 0, 10);
        assertThatThrownBy(() -> ticketService.getTickets(invalidSortBy))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Invalid sortBy field");

        TicketFilterCriteria invalidDirection = new TicketFilterCriteria(
                null, null, null, null, null, null, null, null, "createdAt", "SIDEWAYS", 0, 10);
        assertThatThrownBy(() -> ticketService.getTickets(invalidDirection))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Invalid sortDirection");

        TicketFilterCriteria invalidDate = new TicketFilterCriteria(
                null, null, null, null, null, null, "12-2026-01", null, "createdAt", "DESC", 0, 10);
        assertThatThrownBy(() -> ticketService.getTickets(invalidDate))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Invalid date format");

        TicketFilterCriteria invertedDates = new TicketFilterCriteria(
                null, null, null, null, null, null, "2026-12-15", "2026-12-01", "createdAt", "DESC", 0, 10);
        assertThatThrownBy(() -> ticketService.getTickets(invertedDates))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("fromDate must not be after toDate");
    }

    private Employee buildEmployee(Long id, String name, String email, Role role) {
        Employee employee = new Employee(name, email, role, true);
        employee.setEmployeeId(id);
        return employee;
    }

    private TicketStatus buildStatus(Long id, String name) {
        TicketStatus status = new TicketStatus(name);
        status.setStatusId(id);
        return status;
    }

    private Ticket buildTicket(Long id, Employee creator, Employee assignee, TicketStatus status) {
        Ticket ticket = new Ticket("Laptop issue", "Cannot connect to VPN");
        ticket.setTicketId(id);
        ticket.setEmployee(creator);
        ticket.setAssignedToEmployee(assignee);
        ticket.setCategory(networkCategory);
        ticket.setPriority(highPriority);
        ticket.setStatus(status);
        LocalDateTime now = LocalDateTime.of(2026, 12, 12, 16, 0);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        return ticket;
    }
}

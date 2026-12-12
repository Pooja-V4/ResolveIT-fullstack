package com.workdesk.service.impl;

import com.workdesk.dto.response.CountMetricResponse;
import com.workdesk.dto.response.DashboardSummaryResponse;
import com.workdesk.entity.Employee;
import com.workdesk.entity.Priority;
import com.workdesk.entity.TicketCategory;
import com.workdesk.entity.TicketStatus;
import com.workdesk.enums.Role;
import com.workdesk.repository.PriorityRepository;
import com.workdesk.repository.TicketCategoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusRepository;
import com.workdesk.repository.projection.GroupCountProjection;
import com.workdesk.security.CurrentUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceImplTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketStatusRepository statusRepository;

    @Mock
    private PriorityRepository priorityRepository;

    @Mock
    private TicketCategoryRepository categoryRepository;

    @Mock
    private CurrentUserService currentUserService;

    private DashboardServiceImpl dashboardService;

    private Employee admin;
    private Employee agent;
    private Employee employee;

    @BeforeEach
    void setUp() {
        dashboardService = new DashboardServiceImpl(
                ticketRepository,
                statusRepository,
                priorityRepository,
                categoryRepository,
                currentUserService
        );

        admin = buildEmployee(1L, "Aarav Sharma", Role.ADMIN);
        agent = buildEmployee(20L, "Priya Nair", Role.SUPPORT_AGENT);
        employee = buildEmployee(10L, "Meera Kulkarni", Role.EMPLOYEE);
    }

    @Test
    void getSummary_shouldReturnGlobalMetricsForAdmin() {
        when(currentUserService.getCurrentEmployee()).thenReturn(admin);
        when(ticketRepository.count()).thenReturn(25L);
        when(ticketRepository.countByPriorityPriorityNameIgnoreCase("HIGH")).thenReturn(5L);
        when(ticketRepository.countByAssignedToEmployeeEmployeeId(1L)).thenReturn(2L);
        when(ticketRepository.countAllGroupedByStatus()).thenReturn(List.of(
                projection("OPEN", 8L),
                projection("IN_PROGRESS", 6L),
                projection("RESOLVED", 7L),
                projection("CLOSED", 4L)
        ));

        DashboardSummaryResponse summary = dashboardService.getSummary();

        assertThat(summary.totalTickets()).isEqualTo(25L);
        assertThat(summary.openTickets()).isEqualTo(8L);
        assertThat(summary.inProgressTickets()).isEqualTo(6L);
        assertThat(summary.resolvedTickets()).isEqualTo(7L);
        assertThat(summary.closedTickets()).isEqualTo(4L);
        assertThat(summary.highPriorityTickets()).isEqualTo(5L);
        assertThat(summary.assignedToMeTickets()).isEqualTo(2L);
    }

    @Test
    void getSummary_shouldScopeMetricsToAssignedTicketsForSupportAgent() {
        when(currentUserService.getCurrentEmployee()).thenReturn(agent);
        when(ticketRepository.countByAssignedToEmployeeEmployeeId(20L)).thenReturn(6L);
        when(ticketRepository.countByAssignedToEmployeeEmployeeIdAndPriorityPriorityNameIgnoreCase(20L, "HIGH"))
                .thenReturn(2L);
        when(ticketRepository.countByAssigneeGroupedByStatus(20L)).thenReturn(List.of(
                projection("OPEN", 1L),
                projection("IN_PROGRESS", 3L),
                projection("RESOLVED", 2L)
        ));

        DashboardSummaryResponse summary = dashboardService.getSummary();

        assertThat(summary.totalTickets()).isEqualTo(6L);
        assertThat(summary.openTickets()).isEqualTo(1L);
        assertThat(summary.inProgressTickets()).isEqualTo(3L);
        assertThat(summary.resolvedTickets()).isEqualTo(2L);
        assertThat(summary.closedTickets()).isZero();
        assertThat(summary.highPriorityTickets()).isEqualTo(2L);
        assertThat(summary.assignedToMeTickets()).isEqualTo(6L);
    }

    @Test
    void getSummary_shouldScopeMetricsToCreatedTicketsForEmployee() {
        when(currentUserService.getCurrentEmployee()).thenReturn(employee);
        when(ticketRepository.countByEmployeeEmployeeId(10L)).thenReturn(3L);
        when(ticketRepository.countByEmployeeEmployeeIdAndPriorityPriorityNameIgnoreCase(10L, "HIGH"))
                .thenReturn(1L);
        when(ticketRepository.countByCreatorGroupedByStatus(10L)).thenReturn(List.of(
                projection("OPEN", 2L),
                projection("CLOSED", 1L)
        ));

        DashboardSummaryResponse summary = dashboardService.getSummary();

        assertThat(summary.totalTickets()).isEqualTo(3L);
        assertThat(summary.openTickets()).isEqualTo(2L);
        assertThat(summary.inProgressTickets()).isZero();
        assertThat(summary.resolvedTickets()).isZero();
        assertThat(summary.closedTickets()).isEqualTo(1L);
        assertThat(summary.highPriorityTickets()).isEqualTo(1L);
        assertThat(summary.assignedToMeTickets()).isZero();
    }

    @Test
    void getStatusPriorityAndCategoryCounts_shouldZeroFillMissingLookupBuckets() {
        when(currentUserService.getCurrentEmployee()).thenReturn(admin);
        when(statusRepository.findAllByOrderByStatusIdAsc()).thenReturn(List.of(
                new TicketStatus("OPEN"),
                new TicketStatus("IN_PROGRESS"),
                new TicketStatus("RESOLVED"),
                new TicketStatus("CLOSED")
        ));
        when(ticketRepository.countAllGroupedByStatus()).thenReturn(List.of(
                projection("OPEN", 4L),
                projection("RESOLVED", 1L)
        ));

        List<CountMetricResponse> statusCounts = dashboardService.getStatusCounts();
        assertThat(statusCounts).containsExactly(
                new CountMetricResponse("OPEN", 4L),
                new CountMetricResponse("IN_PROGRESS", 0L),
                new CountMetricResponse("RESOLVED", 1L),
                new CountMetricResponse("CLOSED", 0L)
        );

        when(currentUserService.getCurrentEmployee()).thenReturn(agent);
        when(priorityRepository.findAllByOrderByPriorityIdAsc()).thenReturn(List.of(
                new Priority("LOW"),
                new Priority("MEDIUM"),
                new Priority("HIGH")
        ));
        when(ticketRepository.countByAssigneeGroupedByPriority(20L)).thenReturn(List.of(
                projection("HIGH", 2L)
        ));

        List<CountMetricResponse> priorityCounts = dashboardService.getPriorityCounts();
        assertThat(priorityCounts).containsExactly(
                new CountMetricResponse("LOW", 0L),
                new CountMetricResponse("MEDIUM", 0L),
                new CountMetricResponse("HIGH", 2L)
        );

        when(currentUserService.getCurrentEmployee()).thenReturn(employee);
        when(categoryRepository.findAllByOrderByCategoryNameAsc()).thenReturn(List.of(
                new TicketCategory("HARDWARE"),
                new TicketCategory("NETWORK")
        ));
        when(ticketRepository.countByCreatorGroupedByCategory(10L)).thenReturn(List.of(
                projection("NETWORK", 3L)
        ));

        List<CountMetricResponse> categoryCounts = dashboardService.getCategoryCounts();
        assertThat(categoryCounts).containsExactly(
                new CountMetricResponse("HARDWARE", 0L),
                new CountMetricResponse("NETWORK", 3L)
        );

        verify(ticketRepository).countAllGroupedByStatus();
        verify(ticketRepository).countByAssigneeGroupedByPriority(20L);
        verify(ticketRepository).countByCreatorGroupedByCategory(10L);
    }

    private Employee buildEmployee(Long id, String name, Role role) {
        Employee emp = new Employee(name, name.toLowerCase().replace(" ", ".") + "@workdesk.com", role, true);
        emp.setEmployeeId(id);
        return emp;
    }

    private GroupCountProjection projection(String name, Long count) {
        return new GroupCountProjection() {
            @Override
            public String getName() {
                return name;
            }

            @Override
            public Long getCount() {
                return count;
            }
        };
    }
}

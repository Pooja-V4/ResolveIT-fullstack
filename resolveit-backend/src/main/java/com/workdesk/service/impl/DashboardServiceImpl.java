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
import com.workdesk.service.DashboardService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Implements database-aggregated dashboard statistics scoped strictly to the
 * authenticated user's role ({@code ADMIN}, {@code SUPPORT_AGENT}, or {@code EMPLOYEE}).
 */
@Service
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATUS_RESOLVED = "RESOLVED";
    private static final String STATUS_CLOSED = "CLOSED";
    private static final String PRIORITY_HIGH = "HIGH";

    private final TicketRepository ticketRepository;
    private final TicketStatusRepository statusRepository;
    private final PriorityRepository priorityRepository;
    private final TicketCategoryRepository categoryRepository;
    private final CurrentUserService currentUserService;

    public DashboardServiceImpl(TicketRepository ticketRepository,
                                TicketStatusRepository statusRepository,
                                PriorityRepository priorityRepository,
                                TicketCategoryRepository categoryRepository,
                                CurrentUserService currentUserService) {
        this.ticketRepository = ticketRepository;
        this.statusRepository = statusRepository;
        this.priorityRepository = priorityRepository;
        this.categoryRepository = categoryRepository;
        this.currentUserService = currentUserService;
    }

    @Override
    public DashboardSummaryResponse getSummary() {
        Employee current = currentUserService.getCurrentEmployee();
        Long employeeId = current.getEmployeeId();

        long totalTickets;
        long highPriorityTickets;
        long assignedToMeTickets;
        List<GroupCountProjection> statusProjections;

        if (current.getRole() == Role.ADMIN) {
            totalTickets = ticketRepository.count();
            highPriorityTickets = ticketRepository.countByPriorityPriorityNameIgnoreCase(PRIORITY_HIGH);
            assignedToMeTickets = ticketRepository.countByAssignedToEmployeeEmployeeId(employeeId);
            statusProjections = ticketRepository.countAllGroupedByStatus();
        } else if (current.getRole() == Role.SUPPORT_AGENT) {
            totalTickets = ticketRepository.countByAssignedToEmployeeEmployeeId(employeeId);
            highPriorityTickets = ticketRepository
                    .countByAssignedToEmployeeEmployeeIdAndPriorityPriorityNameIgnoreCase(employeeId, PRIORITY_HIGH);
            assignedToMeTickets = totalTickets;
            statusProjections = ticketRepository.countByAssigneeGroupedByStatus(employeeId);
        } else {
            totalTickets = ticketRepository.countByEmployeeEmployeeId(employeeId);
            highPriorityTickets = ticketRepository
                    .countByEmployeeEmployeeIdAndPriorityPriorityNameIgnoreCase(employeeId, PRIORITY_HIGH);
            assignedToMeTickets = 0L;
            statusProjections = ticketRepository.countByCreatorGroupedByStatus(employeeId);
        }

        Map<String, Long> countsByStatus = toUpperCountMap(statusProjections);

        return new DashboardSummaryResponse(
                totalTickets,
                countsByStatus.getOrDefault(STATUS_OPEN, 0L),
                countsByStatus.getOrDefault(STATUS_IN_PROGRESS, 0L),
                countsByStatus.getOrDefault(STATUS_RESOLVED, 0L),
                countsByStatus.getOrDefault(STATUS_CLOSED, 0L),
                highPriorityTickets,
                assignedToMeTickets
        );
    }

    @Override
    public List<CountMetricResponse> getStatusCounts() {
        Employee current = currentUserService.getCurrentEmployee();
        List<GroupCountProjection> projections = fetchStatusProjections(current);
        List<String> orderedLabels = statusRepository.findAllByOrderByStatusIdAsc()
                .stream()
                .map(TicketStatus::getStatusName)
                .toList();
        return mergeOrderedCounts(orderedLabels, projections);
    }

    @Override
    public List<CountMetricResponse> getPriorityCounts() {
        Employee current = currentUserService.getCurrentEmployee();
        List<GroupCountProjection> projections = fetchPriorityProjections(current);
        List<String> orderedLabels = priorityRepository.findAllByOrderByPriorityIdAsc()
                .stream()
                .map(Priority::getPriorityName)
                .toList();
        return mergeOrderedCounts(orderedLabels, projections);
    }

    @Override
    public List<CountMetricResponse> getCategoryCounts() {
        Employee current = currentUserService.getCurrentEmployee();
        List<GroupCountProjection> projections = fetchCategoryProjections(current);
        List<String> orderedLabels = categoryRepository.findAllByOrderByCategoryNameAsc()
                .stream()
                .map(TicketCategory::getCategoryName)
                .toList();
        return mergeOrderedCounts(orderedLabels, projections);
    }

    private List<GroupCountProjection> fetchStatusProjections(Employee current) {
        if (current.getRole() == Role.ADMIN) {
            return ticketRepository.countAllGroupedByStatus();
        }
        if (current.getRole() == Role.SUPPORT_AGENT) {
            return ticketRepository.countByAssigneeGroupedByStatus(current.getEmployeeId());
        }
        return ticketRepository.countByCreatorGroupedByStatus(current.getEmployeeId());
    }

    private List<GroupCountProjection> fetchPriorityProjections(Employee current) {
        if (current.getRole() == Role.ADMIN) {
            return ticketRepository.countAllGroupedByPriority();
        }
        if (current.getRole() == Role.SUPPORT_AGENT) {
            return ticketRepository.countByAssigneeGroupedByPriority(current.getEmployeeId());
        }
        return ticketRepository.countByCreatorGroupedByPriority(current.getEmployeeId());
    }

    private List<GroupCountProjection> fetchCategoryProjections(Employee current) {
        if (current.getRole() == Role.ADMIN) {
            return ticketRepository.countAllGroupedByCategory();
        }
        if (current.getRole() == Role.SUPPORT_AGENT) {
            return ticketRepository.countByAssigneeGroupedByCategory(current.getEmployeeId());
        }
        return ticketRepository.countByCreatorGroupedByCategory(current.getEmployeeId());
    }

    private Map<String, Long> toUpperCountMap(List<GroupCountProjection> projections) {
        Map<String, Long> result = new LinkedHashMap<>();
        if (projections == null) {
            return result;
        }
        for (GroupCountProjection projection : projections) {
            if (projection.getName() != null) {
                long count = projection.getCount() != null ? projection.getCount() : 0L;
                result.merge(projection.getName().toUpperCase(Locale.ROOT), count, Long::sum);
            }
        }
        return result;
    }

    private List<CountMetricResponse> mergeOrderedCounts(List<String> orderedLabels,
                                                         List<GroupCountProjection> projections) {
        Map<String, Long> countsByUpperLabel = toUpperCountMap(projections);
        List<CountMetricResponse> metrics = new ArrayList<>();

        for (String label : orderedLabels) {
            String key = label.toUpperCase(Locale.ROOT);
            long count = countsByUpperLabel.getOrDefault(key, 0L);
            countsByUpperLabel.remove(key);
            metrics.add(new CountMetricResponse(label, count));
        }

        for (Map.Entry<String, Long> remaining : countsByUpperLabel.entrySet()) {
            metrics.add(new CountMetricResponse(remaining.getKey(), remaining.getValue()));
        }
        return metrics;
    }
}

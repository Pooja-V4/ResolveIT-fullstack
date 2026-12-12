package com.workdesk.service.impl;

import com.workdesk.dto.request.CreateTicketRequest;
import com.workdesk.dto.request.TicketFilterCriteria;
import com.workdesk.dto.request.UpdateTicketRequest;
import com.workdesk.dto.request.UpdateTicketStatusRequest;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.dto.response.TicketResponse;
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
import com.workdesk.mapper.TicketMapper;
import com.workdesk.repository.PriorityRepository;
import com.workdesk.repository.TicketAssignmentHistoryRepository;
import com.workdesk.repository.TicketCategoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusHistoryRepository;
import com.workdesk.repository.TicketStatusRepository;
import com.workdesk.repository.specification.TicketSpecifications;
import com.workdesk.security.CurrentUserService;
import com.workdesk.service.TicketService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Implements ticket CRUD, deletion policies, dynamic search/filter/pagination,
 * and transactional status transitions with immutable status history tracking.
 */
@Service
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {

    private static final String STATUS_OPEN = "OPEN";
    private static final String STATUS_IN_PROGRESS = "IN_PROGRESS";
    private static final String STATUS_RESOLVED = "RESOLVED";
    private static final String STATUS_CLOSED = "CLOSED";
    private static final String INITIAL_HISTORY_REMARKS = "Ticket created";

    private static final Map<String, Set<String>> STANDARD_TRANSITIONS = Map.of(
            STATUS_OPEN, Set.of(STATUS_IN_PROGRESS),
            STATUS_IN_PROGRESS, Set.of(STATUS_RESOLVED),
            STATUS_RESOLVED, Set.of(STATUS_CLOSED),
            STATUS_CLOSED, Set.of()
    );

    private static final Map<String, Set<String>> ADMIN_REOPEN_TRANSITIONS = Map.of(
            STATUS_RESOLVED, Set.of(STATUS_OPEN, STATUS_IN_PROGRESS),
            STATUS_CLOSED, Set.of(STATUS_OPEN, STATUS_IN_PROGRESS)
    );

    private static final Map<String, String> ALLOWED_SORT_FIELDS = Map.of(
            "ticketid", "ticketId",
            "title", "title",
            "createdat", "createdAt",
            "updatedat", "updatedAt",
            "status", "status.statusName",
            "priority", "priority.priorityName",
            "category", "category.categoryName"
    );

    private final TicketRepository ticketRepository;
    private final TicketCategoryRepository categoryRepository;
    private final PriorityRepository priorityRepository;
    private final TicketStatusRepository statusRepository;
    private final TicketStatusHistoryRepository statusHistoryRepository;
    private final TicketAssignmentHistoryRepository assignmentHistoryRepository;
    private final TicketMapper ticketMapper;
    private final CurrentUserService currentUserService;

    public TicketServiceImpl(TicketRepository ticketRepository,
                             TicketCategoryRepository categoryRepository,
                             PriorityRepository priorityRepository,
                             TicketStatusRepository statusRepository,
                             TicketStatusHistoryRepository statusHistoryRepository,
                             TicketAssignmentHistoryRepository assignmentHistoryRepository,
                             TicketMapper ticketMapper,
                             CurrentUserService currentUserService) {
        this.ticketRepository = ticketRepository;
        this.categoryRepository = categoryRepository;
        this.priorityRepository = priorityRepository;
        this.statusRepository = statusRepository;
        this.statusHistoryRepository = statusHistoryRepository;
        this.assignmentHistoryRepository = assignmentHistoryRepository;
        this.ticketMapper = ticketMapper;
        this.currentUserService = currentUserService;
    }

    @Override
    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        Employee creator = currentUserService.getCurrentEmployee();

        TicketCategory category = findCategoryOrThrow(request.categoryId());
        Priority priority = findPriorityOrThrow(request.priorityId());

        TicketStatus openStatus = statusRepository.findByStatusNameIgnoreCase(STATUS_OPEN)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Initial ticket status '" + STATUS_OPEN + "' was not found in database"));

        Ticket ticket = ticketMapper.toEntity(request, creator, category, priority, openStatus);
        Ticket savedTicket = ticketRepository.save(ticket);

        TicketStatusHistory initialHistory = new TicketStatusHistory(
                savedTicket,
                null,
                openStatus,
                creator,
                INITIAL_HISTORY_REMARKS
        );
        statusHistoryRepository.save(initialHistory);

        return ticketMapper.toResponse(savedTicket);
    }

    @Override
    public TicketResponse getTicketById(Long ticketId) {
        Employee current = currentUserService.getCurrentEmployee();
        Ticket ticket = findTicketWithDetailsOrThrow(ticketId);

        TicketAccessValidator.verifyReadAccess(current, ticket);
        return ticketMapper.toResponse(ticket);
    }

    @Override
    public PagedResponse<TicketResponse> getTickets(int page, int size) {
        return getTickets(TicketFilterCriteria.ofPage(page, size));
    }

    @Override
    public PagedResponse<TicketResponse> getTickets(TicketFilterCriteria criteria) {
        Employee current = currentUserService.getCurrentEmployee();
        TicketFilterCriteria safeCriteria = criteria != null ? criteria : TicketFilterCriteria.ofPage(0, 10);

        LocalDateTime fromDateTime = parseDateBoundary(safeCriteria.fromDate(), false, "fromDate");
        LocalDateTime toDateTime = parseDateBoundary(safeCriteria.toDate(), true, "toDate");
        if (fromDateTime != null && toDateTime != null && fromDateTime.isAfter(toDateTime)) {
            throw new BusinessRuleException("fromDate must not be after toDate");
        }

        Sort sort = resolveSort(safeCriteria.sortBy(), safeCriteria.sortDirection());
        int safePage = Math.max(safeCriteria.page(), 0);
        int safeSize = Math.min(Math.max(safeCriteria.size(), 1), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, sort);

        Specification<Ticket> specification = TicketSpecifications.withRoleScope(current)
                .and(TicketSpecifications.withFilters(
                        safeCriteria.search(),
                        safeCriteria.status(),
                        safeCriteria.priority(),
                        safeCriteria.category(),
                        safeCriteria.employeeId(),
                        safeCriteria.assignedTo(),
                        fromDateTime,
                        toDateTime
                ));

        Page<TicketResponse> mappedPage = ticketRepository.findAll(specification, pageable)
                .map(ticketMapper::toResponse);
        return PagedResponse.from(mappedPage);
    }

    @Override
    @Transactional
    public TicketResponse updateTicket(Long ticketId, UpdateTicketRequest request) {
        Employee current = currentUserService.getCurrentEmployee();
        Ticket ticket = findTicketWithDetailsOrThrow(ticketId);

        verifyUpdatePolicy(current, ticket);

        TicketCategory category = findCategoryOrThrow(request.categoryId());
        Priority priority = findPriorityOrThrow(request.priorityId());

        ticketMapper.updateEntity(request, ticket, category, priority);
        Ticket savedTicket = ticketRepository.save(ticket);
        return ticketMapper.toResponse(savedTicket);
    }

    @Override
    @Transactional
    public void deleteTicket(Long ticketId) {
        currentUserService.requireAdmin();
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));

        if (statusHistoryRepository.existsByTicketTicketId(ticketId)
                || assignmentHistoryRepository.existsByTicketTicketId(ticketId)) {
            throw new ResourceConflictException(
                    "Ticket cannot be deleted because immutable audit history records reference this ticket. Close the ticket instead."
            );
        }

        ticketRepository.delete(ticket);
    }

    @Override
    @Transactional
    public TicketResponse updateTicketStatus(Long ticketId, UpdateTicketStatusRequest request) {
        Employee current = currentUserService.getCurrentEmployee();
        Ticket ticket = findTicketWithDetailsOrThrow(ticketId);

        verifyStatusUpdateAuthorization(current, ticket);

        TicketStatus previousStatus = ticket.getStatus();
        TicketStatus targetStatus = statusRepository.findById(request.statusId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Ticket status not found with id: " + request.statusId()));

        validateStatusTransition(current, previousStatus, targetStatus);

        ticket.setStatus(targetStatus);
        Ticket savedTicket = ticketRepository.save(ticket);

        String remarks = (request.remarks() == null || request.remarks().isBlank())
                ? "Status changed from " + previousStatus.getStatusName() + " to " + targetStatus.getStatusName()
                : request.remarks().trim();

        TicketStatusHistory historyEntry = new TicketStatusHistory(
                savedTicket,
                previousStatus,
                targetStatus,
                current,
                remarks
        );
        statusHistoryRepository.save(historyEntry);

        return ticketMapper.toResponse(savedTicket);
    }

    private Ticket findTicketWithDetailsOrThrow(Long ticketId) {
        return ticketRepository.findWithDetailsByTicketId(ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket not found with id: " + ticketId));
    }

    private TicketCategory findCategoryOrThrow(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found with id: " + categoryId));
    }

    private Priority findPriorityOrThrow(Long priorityId) {
        return priorityRepository.findById(priorityId)
                .orElseThrow(() -> new ResourceNotFoundException("Priority not found with id: " + priorityId));
    }

    private Sort resolveSort(String rawSortBy, String rawDirection) {
        String normalizedField = (rawSortBy == null || rawSortBy.isBlank())
                ? "createdat"
                : rawSortBy.trim().toLowerCase(Locale.ROOT);
        String mappedField = ALLOWED_SORT_FIELDS.get(normalizedField);
        if (mappedField == null) {
            throw new BusinessRuleException(
                    "Invalid sortBy field '" + rawSortBy
                            + "'. Allowed values: ticketId, title, createdAt, updatedAt, status, priority, category"
            );
        }

        Sort.Direction direction;
        if (rawDirection == null || rawDirection.isBlank()) {
            direction = Sort.Direction.DESC;
        } else {
            String dirUpper = rawDirection.trim().toUpperCase(Locale.ROOT);
            if ("ASC".equals(dirUpper)) {
                direction = Sort.Direction.ASC;
            } else if ("DESC".equals(dirUpper)) {
                direction = Sort.Direction.DESC;
            } else {
                throw new BusinessRuleException(
                        "Invalid sortDirection '" + rawDirection + "'. Allowed values: ASC, DESC"
                );
            }
        }

        if ("ticketId".equals(mappedField)) {
            return Sort.by(direction, "ticketId");
        }
        return Sort.by(direction, mappedField).and(Sort.by(direction, "ticketId"));
    }

    private LocalDateTime parseDateBoundary(String rawValue, boolean endOfDay, String paramName) {
        if (rawValue == null || rawValue.isBlank()) {
            return null;
        }
        String trimmed = rawValue.trim();
        try {
            if (trimmed.length() == 10) {
                LocalDate date = LocalDate.parse(trimmed);
                return endOfDay ? date.atTime(LocalTime.MAX) : date.atStartOfDay();
            }
            if (trimmed.endsWith("Z") || trimmed.matches(".*[+-]\\d{2}:\\d{2}$")) {
                return OffsetDateTime.parse(trimmed)
                        .withOffsetSameInstant(ZoneOffset.UTC)
                        .toLocalDateTime();
            }
            return LocalDateTime.parse(trimmed);
        } catch (DateTimeParseException ex) {
            try {
                return LocalDateTime.ofInstant(Instant.parse(trimmed), ZoneOffset.UTC);
            } catch (DateTimeParseException ignored) {
                throw new BusinessRuleException(
                        "Invalid date format for '" + paramName + "': '" + rawValue
                                + "'. Use ISO-8601 format (YYYY-MM-DD or YYYY-MM-DDTHH:mm:ss)"
                );
            }
        }
    }

    private void verifyUpdatePolicy(Employee current, Ticket ticket) {
        String currentStatus = ticket.getStatus().getStatusName().toUpperCase(Locale.ROOT);
        if (current.getRole() == Role.ADMIN) {
            if (STATUS_CLOSED.equals(currentStatus)) {
                throw new BusinessRuleException("Closed tickets cannot be edited. Reopen the ticket first.");
            }
            return;
        }

        boolean isCreator = ticket.getEmployee().getEmployeeId().equals(current.getEmployeeId());
        if (!isCreator) {
            throw new ForbiddenException("You do not have permission to update this ticket");
        }
        if (!STATUS_OPEN.equals(currentStatus)) {
            throw new BusinessRuleException("Only OPEN tickets can be edited by the requester");
        }
    }

    private void verifyStatusUpdateAuthorization(Employee current, Ticket ticket) {
        if (current.getRole() == Role.ADMIN) {
            return;
        }
        if (current.getRole() == Role.SUPPORT_AGENT) {
            boolean isAssigned = ticket.getAssignedToEmployee() != null
                    && ticket.getAssignedToEmployee().getEmployeeId().equals(current.getEmployeeId());
            if (!isAssigned) {
                throw new ForbiddenException("Support agents can only update the status of tickets assigned to them");
            }
            return;
        }
        throw new ForbiddenException("Employees are not permitted to update ticket status");
    }

    private void validateStatusTransition(Employee current, TicketStatus previousStatus, TicketStatus targetStatus) {
        String fromName = previousStatus.getStatusName().toUpperCase(Locale.ROOT);
        String toName = targetStatus.getStatusName().toUpperCase(Locale.ROOT);

        if (previousStatus.getStatusId().equals(targetStatus.getStatusId()) || fromName.equals(toName)) {
            throw new InvalidStatusTransitionException("Ticket is already in status '" + previousStatus.getStatusName() + "'");
        }

        Set<String> allowedStandard = STANDARD_TRANSITIONS.getOrDefault(fromName, Set.of());
        if (allowedStandard.contains(toName)) {
            return;
        }

        Set<String> allowedReopen = ADMIN_REOPEN_TRANSITIONS.getOrDefault(fromName, Set.of());
        if (allowedReopen.contains(toName)) {
            if (current.getRole() != Role.ADMIN) {
                throw new ForbiddenException("Only administrators can reopen resolved or closed tickets");
            }
            return;
        }

        throw new InvalidStatusTransitionException(
                "Invalid status transition from '" + previousStatus.getStatusName()
                        + "' to '" + targetStatus.getStatusName() + "'"
        );
    }
}

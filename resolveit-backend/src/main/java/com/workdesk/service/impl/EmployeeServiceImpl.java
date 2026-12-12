package com.workdesk.service.impl;

import com.workdesk.dto.request.CreateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRequest;
import com.workdesk.dto.request.UpdateEmployeeRoleRequest;
import com.workdesk.dto.request.UpdateEmployeeStatusRequest;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import com.workdesk.exception.BusinessRuleException;
import com.workdesk.exception.DuplicateResourceException;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.ResourceConflictException;
import com.workdesk.exception.ResourceNotFoundException;
import com.workdesk.mapper.EmployeeMapper;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.repository.TicketAssignmentHistoryRepository;
import com.workdesk.repository.TicketRepository;
import com.workdesk.repository.TicketStatusHistoryRepository;
import com.workdesk.security.CurrentUserService;
import com.workdesk.service.EmployeeService;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business logic implementation for managing WORKDESK employees, roles, and activation status.
 */
@Service
@Transactional(readOnly = true)
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final TicketRepository ticketRepository;
    private final TicketStatusHistoryRepository ticketStatusHistoryRepository;
    private final TicketAssignmentHistoryRepository ticketAssignmentHistoryRepository;
    private final EmployeeMapper employeeMapper;
    private final CurrentUserService currentUserService;
    private final PasswordEncoder passwordEncoder;

    public EmployeeServiceImpl(EmployeeRepository employeeRepository,
                               TicketRepository ticketRepository,
                               TicketStatusHistoryRepository ticketStatusHistoryRepository,
                               TicketAssignmentHistoryRepository ticketAssignmentHistoryRepository,
                               EmployeeMapper employeeMapper,
                               CurrentUserService currentUserService,
                               PasswordEncoder passwordEncoder) {
        this.employeeRepository = employeeRepository;
        this.ticketRepository = ticketRepository;
        this.ticketStatusHistoryRepository = ticketStatusHistoryRepository;
        this.ticketAssignmentHistoryRepository = ticketAssignmentHistoryRepository;
        this.employeeMapper = employeeMapper;
        this.currentUserService = currentUserService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public List<EmployeeResponse> getAllEmployees(Role role, Boolean active) {
        currentUserService.requireAdmin();

        return employeeRepository.findAll(Sort.by(Sort.Direction.ASC, "employeeId"))
                .stream()
                .filter(employee -> role == null || employee.getRole() == role)
                .filter(employee -> active == null || active.equals(employee.getActive()))
                .map(employeeMapper::toResponse)
                .toList();
    }

    @Override
    public EmployeeResponse getEmployeeById(Long employeeId) {
        Employee currentEmployee = currentUserService.getCurrentEmployee();
        if (currentEmployee.getRole() != Role.ADMIN && !currentEmployee.getEmployeeId().equals(employeeId)) {
            throw new ForbiddenException("You do not have permission to view another employee's profile");
        }

        Employee employee = findEmployeeOrThrow(employeeId);
        return employeeMapper.toResponse(employee);
    }

    @Override
    @Transactional
    public EmployeeResponse createEmployee(CreateEmployeeRequest request) {
        currentUserService.requireAdmin();

        String normalizedEmail = request.email().trim().toLowerCase();
        if (employeeRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("An employee with email '" + normalizedEmail + "' already exists");
        }

        Employee employee = employeeMapper.toEntity(request);
        if (request.password() != null && !request.password().isBlank()) {
            employee.setPasswordHash(passwordEncoder.encode(request.password()));
        }
        Employee saved = employeeRepository.save(employee);
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployee(Long employeeId, UpdateEmployeeRequest request) {
        Employee currentAdmin = currentUserService.requireAdmin();
        Employee employee = findEmployeeOrThrow(employeeId);

        String normalizedEmail = request.email().trim().toLowerCase();
        if (employeeRepository.existsByEmailIgnoreCaseAndEmployeeIdNot(normalizedEmail, employeeId)) {
            throw new DuplicateResourceException("An employee with email '" + normalizedEmail + "' already exists");
        }

        if (currentAdmin.getEmployeeId().equals(employeeId)) {
            if (Boolean.FALSE.equals(request.active())) {
                throw new BusinessRuleException("Administrators cannot deactivate their own account");
            }
            if (request.role() != Role.ADMIN) {
                throw new BusinessRuleException("Administrators cannot remove their own ADMIN role");
            }
        }

        employeeMapper.updateEntity(request, employee);
        Employee saved = employeeRepository.save(employee);
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployeeRole(Long employeeId, UpdateEmployeeRoleRequest request) {
        Employee currentAdmin = currentUserService.requireAdmin();
        Employee employee = findEmployeeOrThrow(employeeId);

        if (currentAdmin.getEmployeeId().equals(employeeId) && request.role() != Role.ADMIN) {
            throw new BusinessRuleException("Administrators cannot remove their own ADMIN role");
        }

        employee.setRole(request.role());
        Employee saved = employeeRepository.save(employee);
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public EmployeeResponse updateEmployeeStatus(Long employeeId, UpdateEmployeeStatusRequest request) {
        Employee currentAdmin = currentUserService.requireAdmin();
        Employee employee = findEmployeeOrThrow(employeeId);

        if (currentAdmin.getEmployeeId().equals(employeeId) && Boolean.FALSE.equals(request.active())) {
            throw new BusinessRuleException("Administrators cannot deactivate their own account");
        }

        employee.setActive(request.active());
        Employee saved = employeeRepository.save(employee);
        return employeeMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteEmployee(Long employeeId) {
        Employee currentAdmin = currentUserService.requireAdmin();
        Employee employee = findEmployeeOrThrow(employeeId);

        if (currentAdmin.getEmployeeId().equals(employeeId)) {
            throw new BusinessRuleException("Administrators cannot delete their own account");
        }

        if (hasHistoricalReferences(employeeId)) {
            throw new ResourceConflictException(
                    "Employee cannot be deleted because historical ticket or audit records reference this employee. Deactivate the employee instead."
            );
        }

        employeeRepository.delete(employee);
    }

    private Employee findEmployeeOrThrow(Long employeeId) {
        return employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with id: " + employeeId));
    }

    private boolean hasHistoricalReferences(Long employeeId) {
        return ticketRepository.existsByEmployeeEmployeeId(employeeId)
                || ticketRepository.existsByAssignedToEmployeeEmployeeId(employeeId)
                || ticketStatusHistoryRepository.existsByChangedByEmployeeEmployeeId(employeeId)
                || ticketAssignmentHistoryRepository.existsByChangedByEmployeeEmployeeId(employeeId)
                || ticketAssignmentHistoryRepository.existsByPreviousAgentEmployeeIdOrNewAgentEmployeeId(
                        employeeId, employeeId);
    }
}

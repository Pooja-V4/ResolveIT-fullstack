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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private TicketStatusHistoryRepository statusHistoryRepository;

    @Mock
    private TicketAssignmentHistoryRepository assignmentHistoryRepository;

    @Mock
    private CurrentUserService currentUserService;

    private PasswordEncoder passwordEncoder;
    private EmployeeServiceImpl employeeService;

    private Employee admin;
    private Employee agent;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        employeeService = new EmployeeServiceImpl(
                employeeRepository,
                ticketRepository,
                statusHistoryRepository,
                assignmentHistoryRepository,
                new EmployeeMapper(),
                currentUserService,
                passwordEncoder
        );

        admin = new Employee("Aarav Sharma", "aarav@workdesk.com", Role.ADMIN, true);
        admin.setEmployeeId(1L);

        agent = new Employee("Priya Nair", "priya@workdesk.com", Role.SUPPORT_AGENT, true);
        agent.setEmployeeId(2L);
    }

    @Test
    void createEmployee_shouldEncodePasswordAndRejectDuplicateEmail() {
        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(employeeRepository.existsByEmailIgnoreCase("rohan@workdesk.com")).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> {
            Employee saved = inv.getArgument(0);
            saved.setEmployeeId(3L);
            return saved;
        });

        EmployeeResponse response = employeeService.createEmployee(
                new CreateEmployeeRequest("Rohan Verma", "  ROHAN@workdesk.com ", Role.EMPLOYEE, true, "TempPass123!"));

        assertThat(response.employeeId()).isEqualTo(3L);
        assertThat(response.email()).isEqualTo("rohan@workdesk.com");

        ArgumentCaptor<Employee> captor = ArgumentCaptor.forClass(Employee.class);
        verify(employeeRepository).save(captor.capture());
        assertThat(passwordEncoder.matches("TempPass123!", captor.getValue().getPasswordHash())).isTrue();

        when(employeeRepository.existsByEmailIgnoreCase("rohan@workdesk.com")).thenReturn(true);
        assertThatThrownBy(() -> employeeService.createEmployee(
                new CreateEmployeeRequest("Rohan", "rohan@workdesk.com", Role.EMPLOYEE, true, "TempPass123!")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateSelfAndGetEmployee_shouldEnforceAuthorizationAndSelfProtectionRules() {
        when(currentUserService.getCurrentEmployee()).thenReturn(agent);
        assertThatThrownBy(() -> employeeService.getEmployeeById(1L))
                .isInstanceOf(ForbiddenException.class);

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> employeeService.updateEmployeeRole(1L, new UpdateEmployeeRoleRequest(Role.EMPLOYEE)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("own ADMIN role");

        assertThatThrownBy(() -> employeeService.updateEmployeeStatus(1L, new UpdateEmployeeStatusRequest(false)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("deactivate their own account");
    }

    @Test
    void deleteEmployee_shouldBlockDeletionWhenHistoricalReferencesExist() {
        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(employeeRepository.findById(2L)).thenReturn(Optional.of(agent));
        when(ticketRepository.existsByEmployeeEmployeeId(2L)).thenReturn(false);
        when(ticketRepository.existsByAssignedToEmployeeEmployeeId(2L)).thenReturn(false);
        when(statusHistoryRepository.existsByChangedByEmployeeEmployeeId(2L)).thenReturn(false);
        when(assignmentHistoryRepository.existsByChangedByEmployeeEmployeeId(2L)).thenReturn(false);
        when(assignmentHistoryRepository.existsByPreviousAgentEmployeeIdOrNewAgentEmployeeId(2L, 2L)).thenReturn(true);

        assertThatThrownBy(() -> employeeService.deleteEmployee(2L))
                .isInstanceOf(ResourceConflictException.class)
                .hasMessageContaining("Deactivate the employee instead");

        verify(employeeRepository, never()).delete(any());
    }

    @Test
    void getAllUpdateAndDeleteEmployee_shouldFilterAndEnforceConstraints() {
        Employee inactive = new Employee("Vikram Rao", "vikram@workdesk.com", Role.SUPPORT_AGENT, false);
        inactive.setEmployeeId(3L);

        when(currentUserService.requireAdmin()).thenReturn(admin);
        when(employeeRepository.findAll(any(Sort.class))).thenReturn(List.of(admin, agent, inactive));

        List<EmployeeResponse> activeAgents = employeeService.getAllEmployees(Role.SUPPORT_AGENT, true);
        assertThat(activeAgents).hasSize(1);
        assertThat(activeAgents.get(0).employeeId()).isEqualTo(2L);

        when(employeeRepository.findById(2L)).thenReturn(Optional.of(agent));
        when(employeeRepository.existsByEmailIgnoreCaseAndEmployeeIdNot("aarav@workdesk.com", 2L)).thenReturn(true);
        assertThatThrownBy(() -> employeeService.updateEmployee(
                2L, new UpdateEmployeeRequest("Priya", "aarav@workdesk.com", Role.SUPPORT_AGENT, true)))
                .isInstanceOf(DuplicateResourceException.class);

        when(employeeRepository.findById(3L)).thenReturn(Optional.of(inactive));
        when(ticketRepository.existsByEmployeeEmployeeId(3L)).thenReturn(false);
        when(ticketRepository.existsByAssignedToEmployeeEmployeeId(3L)).thenReturn(false);
        when(statusHistoryRepository.existsByChangedByEmployeeEmployeeId(3L)).thenReturn(false);
        when(assignmentHistoryRepository.existsByChangedByEmployeeEmployeeId(3L)).thenReturn(false);
        when(assignmentHistoryRepository.existsByPreviousAgentEmployeeIdOrNewAgentEmployeeId(3L, 3L)).thenReturn(false);

        employeeService.deleteEmployee(3L);
        verify(employeeRepository).delete(inactive);

        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> employeeService.deleteEmployee(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

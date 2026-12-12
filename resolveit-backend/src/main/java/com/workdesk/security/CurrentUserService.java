package com.workdesk.security;

import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.UnauthorizedException;
import com.workdesk.repository.EmployeeRepository;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Arrays;

/**
 * Resolves the currently authenticated {@link Employee} from Spring Security's context
 * and enforces service-layer role authorization checks.
 */
@Component
public class CurrentUserService {

    private final EmployeeRepository employeeRepository;

    public CurrentUserService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public Employee getCurrentEmployee() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new UnauthorizedException("Authentication is required to access this resource");
        }

        String email = authentication.getName();
        Employee employee = employeeRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated employee account was not found"));

        if (!Boolean.TRUE.equals(employee.getActive())) {
            throw new ForbiddenException("Your employee account is deactivated");
        }
        return employee;
    }

    public Employee requireRole(Role... allowedRoles) {
        Employee employee = getCurrentEmployee();
        boolean permitted = Arrays.stream(allowedRoles).anyMatch(role -> role == employee.getRole());
        if (!permitted) {
            throw new ForbiddenException("You do not have permission to perform this action");
        }
        return employee;
    }

    public Employee requireAdmin() {
        return requireRole(Role.ADMIN);
    }
}

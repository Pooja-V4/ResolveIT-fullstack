package com.workdesk.security;

import com.workdesk.entity.Employee;
import com.workdesk.repository.EmployeeRepository;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Loads {@link Employee} credentials and Spring Security {@code ROLE_*} authorities
 * from PostgreSQL by email address.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final EmployeeRepository employeeRepository;

    public CustomUserDetailsService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        Employee employee = employeeRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UsernameNotFoundException("Employee not found with email: " + email));

        boolean active = Boolean.TRUE.equals(employee.getActive());
        String passwordHash = employee.getPasswordHash() != null ? employee.getPasswordHash() : "";

        return User.builder()
                .username(employee.getEmail())
                .password(passwordHash)
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + employee.getRole().name())))
                .disabled(!active)
                .accountExpired(false)
                .credentialsExpired(false)
                .accountLocked(false)
                .build();
    }
}

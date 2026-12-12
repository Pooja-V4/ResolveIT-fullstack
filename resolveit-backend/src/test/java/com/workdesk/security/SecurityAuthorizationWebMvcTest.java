package com.workdesk.security;

import com.workdesk.config.CorsConfig;
import com.workdesk.config.SecurityConfig;
import com.workdesk.controller.EmployeeController;
import com.workdesk.controller.TicketAssignmentController;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.dto.response.PagedResponse;
import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.service.EmployeeService;
import com.workdesk.service.TicketAssignmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {TicketAssignmentController.class, EmployeeController.class})
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        TokenRevocationService.class,
        CustomUserDetailsService.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=phase20-security-authorization-test-secret-32-bytes",
        "app.jwt.access-token-expiration-ms=900000",
        "app.jwt.refresh-token-expiration-ms=604800000",
        "app.cors.allowed-origins=http://localhost:8443"
})
class SecurityAuthorizationWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private TokenRevocationService revocationService;

    @MockitoBean
    private TicketAssignmentService ticketAssignmentService;

    @MockitoBean
    private EmployeeService employeeService;

    @MockitoBean
    private EmployeeRepository employeeRepository;

    @Test
    void shouldEnforceJwtAuthenticationAndRoleBasedAuthorization() throws Exception {
        Employee employee = buildEmployee(10L, "Meera", "meera@workdesk.com", Role.EMPLOYEE);
        Employee agent = buildEmployee(20L, "Priya", "priya@workdesk.com", Role.SUPPORT_AGENT);
        Employee admin = buildEmployee(1L, "Aarav", "aarav@workdesk.com", Role.ADMIN);

        when(employeeRepository.findByEmailIgnoreCase("meera@workdesk.com")).thenReturn(Optional.of(employee));
        when(employeeRepository.findByEmailIgnoreCase("priya@workdesk.com")).thenReturn(Optional.of(agent));
        when(employeeRepository.findByEmailIgnoreCase("aarav@workdesk.com")).thenReturn(Optional.of(admin));

        // 1. Unauthenticated request -> 401
        mockMvc.perform(get("/api/v1/agents/tickets"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));

        // 2. EMPLOYEE calling /api/v1/agents/tickets -> 403 from SecurityConfig URL rule
        String employeeToken = jwtService.generateAccessToken(employee);
        mockMvc.perform(get("/api/v1/agents/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + employeeToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        // 3. SUPPORT_AGENT calling /api/v1/agents/tickets -> 200 OK
        when(ticketAssignmentService.getAssignedTicketsForCurrentAgent(0, 10))
                .thenReturn(new PagedResponse<>(List.of(), 0, 10, 0L, 0, true));
        String agentToken = jwtService.generateAccessToken(agent);
        mockMvc.perform(get("/api/v1/agents/tickets")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + agentToken))
                .andExpect(status().isOk());

        // 4. Service-layer ForbiddenException on /api/v1/employees -> 403 JSON via GlobalExceptionHandler
        when(employeeService.getAllEmployees(null, null))
                .thenThrow(new ForbiddenException("Admin required"));
        mockMvc.perform(get("/api/v1/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + employeeToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Admin required"));

        // 5. ADMIN calling /api/v1/employees -> 200 OK
        doReturn(List.of(new EmployeeResponse(1L, "Aarav", "aarav@workdesk.com", Role.ADMIN, true)))
                .when(employeeService).getAllEmployees(null, null);
        String adminToken = jwtService.generateAccessToken(admin);
        mockMvc.perform(get("/api/v1/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("ADMIN"));

        // 6. Revoked token -> 401 Unauthorized
        String tokenId = jwtService.parseAndValidate(adminToken, JwtService.TOKEN_TYPE_ACCESS).getId();
        revocationService.revoke(tokenId, Instant.now().plusSeconds(600));
        mockMvc.perform(get("/api/v1/employees")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnauthorized());
    }

    private Employee buildEmployee(Long id, String name, String email, Role role) {
        Employee emp = new Employee(name, email, role, true);
        emp.setEmployeeId(id);
        emp.setPasswordHash("hashed");
        return emp;
    }
}

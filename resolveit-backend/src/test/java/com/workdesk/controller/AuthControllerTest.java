package com.workdesk.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.workdesk.config.CorsConfig;
import com.workdesk.config.SecurityConfig;
import com.workdesk.dto.request.LoginRequest;
import com.workdesk.dto.request.RefreshTokenRequest;
import com.workdesk.dto.response.AuthResponse;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.security.CustomUserDetailsService;
import com.workdesk.security.JwtAuthenticationFilter;
import com.workdesk.security.JwtService;
import com.workdesk.security.TokenRevocationService;
import com.workdesk.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuthController.class)
@Import({
        SecurityConfig.class,
        CorsConfig.class,
        JwtAuthenticationFilter.class,
        JwtService.class,
        TokenRevocationService.class,
        CustomUserDetailsService.class
})
@TestPropertySource(properties = {
        "app.jwt.secret=phase16-auth-controller-test-secret-key-min-32-bytes",
        "app.jwt.access-token-expiration-ms=900000",
        "app.jwt.refresh-token-expiration-ms=604800000",
        "app.cors.allowed-origins=http://localhost:8443"
})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private EmployeeRepository employeeRepository;

    @Test
    void loginAndRefresh_shouldBePermittedWithoutToken() throws Exception {
        EmployeeResponse emp = new EmployeeResponse(1L, "Aarav Sharma", "aarav@workdesk.com", Role.ADMIN, true);
        AuthResponse auth = new AuthResponse("access-1", "refresh-1", "Bearer", 900_000L, emp);

        when(authService.login(any(LoginRequest.class))).thenReturn(auth);
        when(authService.refresh(any(RefreshTokenRequest.class))).thenReturn(auth);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("aarav@workdesk.com", "Secret123!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("access-1"))
                .andExpect(jsonPath("$.tokenType").value("Bearer"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new RefreshTokenRequest("refresh-1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").value("refresh-1"));
    }

    @Test
    void me_shouldReturnUnauthorizedJsonWithoutTokenAndOkWithValidJwt() throws Exception {
        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/v1/auth/me"));

        Employee employee = new Employee("Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE, true);
        employee.setEmployeeId(10L);
        employee.setPasswordHash("hashed");
        when(employeeRepository.findByEmailIgnoreCase("meera@workdesk.com")).thenReturn(Optional.of(employee));
        when(authService.getCurrentUser()).thenReturn(
                new EmployeeResponse(10L, "Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE, true));

        String accessToken = jwtService.generateAccessToken(employee);

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.employeeId").value(10))
                .andExpect(jsonPath("$.email").value("meera@workdesk.com"));

        mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isNoContent());

        verify(authService).logout(any(), any());
    }
}

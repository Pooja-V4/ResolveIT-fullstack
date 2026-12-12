package com.workdesk.service.impl;

import com.workdesk.dto.request.LoginRequest;
import com.workdesk.dto.request.RefreshTokenRequest;
import com.workdesk.dto.response.AuthResponse;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.UnauthorizedException;
import com.workdesk.mapper.EmployeeMapper;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.security.CurrentUserService;
import com.workdesk.security.JwtService;
import com.workdesk.security.TokenRevocationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    private static final String TEST_SECRET = "workdesk-auth-service-test-secret-key-32-bytes";

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private CurrentUserService currentUserService;

    private PasswordEncoder passwordEncoder;
    private JwtService jwtService;
    private TokenRevocationService revocationService;
    private AuthServiceImpl authService;

    private Employee activeEmployee;
    private Employee inactiveEmployee;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        jwtService = new JwtService(TEST_SECRET, 900_000L, 604_800_000L);
        revocationService = new TokenRevocationService();
        authService = new AuthServiceImpl(
                employeeRepository,
                passwordEncoder,
                jwtService,
                revocationService,
                currentUserService,
                new EmployeeMapper()
        );

        activeEmployee = new Employee("Meera Kulkarni", "meera@workdesk.com", Role.EMPLOYEE, true);
        activeEmployee.setEmployeeId(10L);
        activeEmployee.setPasswordHash(passwordEncoder.encode("Secret123!"));

        inactiveEmployee = new Employee("Vikram Rao", "vikram@workdesk.com", Role.SUPPORT_AGENT, false);
        inactiveEmployee.setEmployeeId(22L);
        inactiveEmployee.setPasswordHash(passwordEncoder.encode("Secret123!"));
    }

    @Test
    void login_shouldIssueTokensForValidCredentialsAndRejectBadCredentialsOrInactive() {
        when(employeeRepository.findByEmailIgnoreCase("meera@workdesk.com"))
                .thenReturn(Optional.of(activeEmployee));

        AuthResponse response = authService.login(new LoginRequest("  MEERA@workdesk.com ", "Secret123!"));
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInMs()).isEqualTo(900_000L);
        assertThat(response.accessToken()).isNotBlank();
        assertThat(response.refreshToken()).isNotBlank();
        assertThat(response.employee().email()).isEqualTo("meera@workdesk.com");

        assertThatThrownBy(() -> authService.login(new LoginRequest("meera@workdesk.com", "WrongPass!")))
                .isInstanceOf(UnauthorizedException.class);

        when(employeeRepository.findByEmailIgnoreCase("vikram@workdesk.com"))
                .thenReturn(Optional.of(inactiveEmployee));
        assertThatThrownBy(() -> authService.login(new LoginRequest("vikram@workdesk.com", "Secret123!")))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void refresh_shouldRotateRefreshTokenAndRejectReuse() {
        when(employeeRepository.findByEmailIgnoreCase("meera@workdesk.com"))
                .thenReturn(Optional.of(activeEmployee));

        AuthResponse loginResponse = authService.login(new LoginRequest("meera@workdesk.com", "Secret123!"));
        String firstRefresh = loginResponse.refreshToken();

        AuthResponse refreshed = authService.refresh(new RefreshTokenRequest(firstRefresh));
        assertThat(refreshed.accessToken()).isNotBlank();
        assertThat(refreshed.refreshToken()).isNotEqualTo(firstRefresh);

        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest(firstRefresh)))
                .isInstanceOf(UnauthorizedException.class)
                .hasMessageContaining("revoked");
    }

    @Test
    void logout_shouldRevokeBothAccessAndRefreshTokens() {
        when(employeeRepository.findByEmailIgnoreCase("meera@workdesk.com"))
                .thenReturn(Optional.of(activeEmployee));

        AuthResponse loginResponse = authService.login(new LoginRequest("meera@workdesk.com", "Secret123!"));
        String accessId = jwtService.parseAndValidate(loginResponse.accessToken(), JwtService.TOKEN_TYPE_ACCESS).getId();

        authService.logout("Bearer " + loginResponse.accessToken(), new RefreshTokenRequest(loginResponse.refreshToken()));

        assertThat(revocationService.isRevoked(accessId)).isTrue();
        assertThatThrownBy(() -> authService.refresh(new RefreshTokenRequest(loginResponse.refreshToken())))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void getCurrentUser_shouldReturnMappedCurrentEmployee() {
        when(currentUserService.getCurrentEmployee()).thenReturn(activeEmployee);

        EmployeeResponse me = authService.getCurrentUser();
        assertThat(me.employeeId()).isEqualTo(10L);
        assertThat(me.email()).isEqualTo("meera@workdesk.com");
    }
}

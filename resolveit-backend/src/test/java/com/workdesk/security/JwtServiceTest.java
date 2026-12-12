package com.workdesk.security;

import com.workdesk.entity.Employee;
import com.workdesk.enums.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String TEST_SECRET = "workdesk-test-secret-key-minimum-32-bytes-long";

    @Test
    void generateAndParseTokens_shouldEnforceTokenTypeIsolation() {
        JwtService jwtService = new JwtService(TEST_SECRET, 900_000L, 604_800_000L);
        Employee employee = new Employee("Aarav Sharma", "aarav@workdesk.com", Role.ADMIN, true);
        employee.setEmployeeId(1L);

        String accessToken = jwtService.generateAccessToken(employee);
        String refreshToken = jwtService.generateRefreshToken(employee);

        Claims accessClaims = jwtService.parseAndValidate(accessToken, JwtService.TOKEN_TYPE_ACCESS);
        assertThat(accessClaims.getSubject()).isEqualTo("aarav@workdesk.com");
        assertThat(accessClaims.get("employeeId", Long.class)).isEqualTo(1L);
        assertThat(accessClaims.get("role", String.class)).isEqualTo("ADMIN");
        assertThat(accessClaims.getId()).isNotBlank();

        Claims refreshClaims = jwtService.parseAndValidate(refreshToken, JwtService.TOKEN_TYPE_REFRESH);
        assertThat(refreshClaims.getSubject()).isEqualTo("aarav@workdesk.com");

        assertThatThrownBy(() -> jwtService.parseAndValidate(refreshToken, JwtService.TOKEN_TYPE_ACCESS))
                .isInstanceOf(JwtException.class);
        assertThatThrownBy(() -> jwtService.parseAndValidate(accessToken, JwtService.TOKEN_TYPE_REFRESH))
                .isInstanceOf(JwtException.class);
    }

    @Test
    void constructor_shouldRejectShortOrBlankSecret() {
        assertThatThrownBy(() -> new JwtService("too-short", 900_000L, 604_800_000L))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("32 bytes");

        assertThatThrownBy(() -> new JwtService("   ", 900_000L, 604_800_000L))
                .isInstanceOf(IllegalStateException.class);
    }
}

package com.workdesk.service.impl;

import com.workdesk.dto.request.LoginRequest;
import com.workdesk.dto.request.RefreshTokenRequest;
import com.workdesk.dto.response.AuthResponse;
import com.workdesk.dto.response.EmployeeResponse;
import com.workdesk.entity.Employee;
import com.workdesk.exception.ForbiddenException;
import com.workdesk.exception.UnauthorizedException;
import com.workdesk.mapper.EmployeeMapper;
import com.workdesk.repository.EmployeeRepository;
import com.workdesk.security.CurrentUserService;
import com.workdesk.security.JwtService;
import com.workdesk.security.TokenRevocationService;
import com.workdesk.service.AuthService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

/**
 * Implements local BCrypt authentication, JWT access/refresh token issuance,
 * refresh token rotation, and token revocation on logout.
 */
@Service
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private static final String TOKEN_TYPE_BEARER = "Bearer";
    private static final String BEARER_PREFIX = "Bearer ";

    private final EmployeeRepository employeeRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final TokenRevocationService tokenRevocationService;
    private final CurrentUserService currentUserService;
    private final EmployeeMapper employeeMapper;

    public AuthServiceImpl(EmployeeRepository employeeRepository,
                           PasswordEncoder passwordEncoder,
                           JwtService jwtService,
                           TokenRevocationService tokenRevocationService,
                           CurrentUserService currentUserService,
                           EmployeeMapper employeeMapper) {
        this.employeeRepository = employeeRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.tokenRevocationService = tokenRevocationService;
        this.currentUserService = currentUserService;
        this.employeeMapper = employeeMapper;
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        Employee employee = employeeRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (employee.getPasswordHash() == null || employee.getPasswordHash().isBlank()) {
            throw new UnauthorizedException("Password login is not configured for this employee account");
        }
        if (!passwordEncoder.matches(request.password(), employee.getPasswordHash())) {
            throw new UnauthorizedException("Invalid email or password");
        }
        if (!Boolean.TRUE.equals(employee.getActive())) {
            throw new ForbiddenException("Your employee account is deactivated");
        }

        return issueAuthResponse(employee);
    }

    @Override
    public AuthResponse refresh(RefreshTokenRequest request) {
        Claims claims;
        try {
            claims = jwtService.parseAndValidate(request.refreshToken().trim(), JwtService.TOKEN_TYPE_REFRESH);
        } catch (JwtException | IllegalArgumentException ex) {
            throw new UnauthorizedException("Invalid or expired refresh token");
        }

        if (tokenRevocationService.isRevoked(claims.getId())) {
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        String email = claims.getSubject();
        Employee employee = employeeRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new UnauthorizedException("Authenticated employee account was not found"));

        if (!Boolean.TRUE.equals(employee.getActive())) {
            throw new ForbiddenException("Your employee account is deactivated");
        }

        tokenRevocationService.revoke(claims.getId(), claims.getExpiration().toInstant());
        return issueAuthResponse(employee);
    }

    @Override
    public void logout(String authorizationHeader, RefreshTokenRequest request) {
        if (authorizationHeader != null && authorizationHeader.startsWith(BEARER_PREFIX)) {
            String accessToken = authorizationHeader.substring(BEARER_PREFIX.length()).trim();
            revokeIfValid(accessToken, JwtService.TOKEN_TYPE_ACCESS);
        }
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            revokeIfValid(request.refreshToken().trim(), JwtService.TOKEN_TYPE_REFRESH);
        }
    }

    @Override
    public EmployeeResponse getCurrentUser() {
        Employee employee = currentUserService.getCurrentEmployee();
        return employeeMapper.toResponse(employee);
    }

    private AuthResponse issueAuthResponse(Employee employee) {
        String accessToken = jwtService.generateAccessToken(employee);
        String refreshToken = jwtService.generateRefreshToken(employee);
        return new AuthResponse(
                accessToken,
                refreshToken,
                TOKEN_TYPE_BEARER,
                jwtService.getAccessTokenExpirationMs(),
                employeeMapper.toResponse(employee)
        );
    }

    private void revokeIfValid(String token, String expectedType) {
        if (token.isEmpty()) {
            return;
        }
        try {
            Claims claims = jwtService.parseAndValidate(token, expectedType);
            if (claims.getExpiration() != null) {
                tokenRevocationService.revoke(claims.getId(), claims.getExpiration().toInstant());
            }
        } catch (JwtException | IllegalArgumentException ignored) {
            // Logout remains idempotent if a token is already expired or malformed.
        }
    }
}

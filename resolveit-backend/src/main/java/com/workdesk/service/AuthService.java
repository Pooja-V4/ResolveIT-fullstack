package com.workdesk.service;

import com.workdesk.dto.request.LoginRequest;
import com.workdesk.dto.request.RefreshTokenRequest;
import com.workdesk.dto.response.AuthResponse;
import com.workdesk.dto.response.EmployeeResponse;

/**
 * Service contract for JWT authentication, refresh token rotation, logout,
 * and authenticated employee profile retrieval.
 */
public interface AuthService {

    AuthResponse login(LoginRequest request);

    AuthResponse refresh(RefreshTokenRequest request);

    void logout(String authorizationHeader, RefreshTokenRequest request);

    EmployeeResponse getCurrentUser();
}

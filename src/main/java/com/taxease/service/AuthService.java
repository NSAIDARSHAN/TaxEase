package com.taxease.service;

import com.taxease.dto.request.LoginRequest;
import com.taxease.dto.request.RegisterRequest;
import com.taxease.dto.response.AuthResponse;
import com.taxease.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Authentication Service Interface for Registration, Login, and Session Termination.
 */
public interface AuthService {

    /**
     * Registers a new user account with encrypted password, default role, profile, and audit log.
     *
     * @param request Registration details
     * @param httpRequest HTTP servlet request for IP/UserAgent auditing
     * @return Authentication response with JWT token
     */
    AuthResponse register(RegisterRequest request, HttpServletRequest httpRequest);

    /**
     * Authenticates user credentials, generates stateless JWT, and records audit log.
     *
     * @param request Login credentials
     * @param httpRequest HTTP servlet request for IP/UserAgent auditing
     * @return Authentication response with JWT token
     */
    AuthResponse login(LoginRequest request, HttpServletRequest httpRequest);

    /**
     * Logs out the user and records audit log.
     *
     * @param principal Currently authenticated principal
     * @param httpRequest HTTP servlet request for IP/UserAgent auditing
     */
    void logout(UserPrincipal principal, HttpServletRequest httpRequest);
}

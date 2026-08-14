package com.taxease.service.impl;

import com.taxease.dto.request.LoginRequest;
import com.taxease.dto.request.RegisterRequest;
import com.taxease.dto.response.AuthResponse;
import com.taxease.entity.*;
import com.taxease.entity.enums.AuditActionType;
import com.taxease.entity.enums.RoleType;
import com.taxease.exception.AccountSuspendedException;
import com.taxease.exception.InvalidCredentialsException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.exception.UserAlreadyExistsException;
import com.taxease.repository.*;
import com.taxease.security.JwtTokenProvider;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Production implementation of AuthService.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserProfileRepository userProfileRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request, HttpServletRequest httpRequest) {
        log.info("Processing registration for email: {}", request.getEmail());

        // 1. Check duplicate email
        if (userRepository.existsByEmail(request.getEmail().toLowerCase().trim())) {
            log.warn("Registration rejected - Duplicate email: {}", request.getEmail());
            throw new UserAlreadyExistsException("An account with email " + request.getEmail() + " already exists");
        }

        // 2. Resolve default ROLE_USER
        Role userRole = roleRepository.findByName(RoleType.ROLE_USER)
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .name(RoleType.ROLE_USER)
                        .description("Standard user role")
                        .build()));

        // 3. Create User entity with hashed password
        User user = User.builder()
                .email(request.getEmail().toLowerCase().trim())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .fullName(request.getFullName().trim())
                .phoneNumber(request.getPhoneNumber())
                .isActive(true)
                .isVerified(false)
                .build();

        User savedUser = userRepository.save(user);

        // 4. Assign Role
        UserRole userRoleMapping = UserRole.builder()
                .user(savedUser)
                .role(userRole)
                .build();
        userRoleRepository.save(userRoleMapping);
        savedUser.getUserRoles().add(userRoleMapping);

        // 5. Create Profile
        UserProfile profile = UserProfile.builder()
                .user(savedUser)
                .panNumber(request.getPanNumber() != null ? request.getPanNumber().toUpperCase().trim() : null)
                .dateOfBirth(request.getDateOfBirth())
                .residentialStatus(request.getResidentialStatus())
                .ageCategory(request.getAgeCategory())
                .employmentType(request.getEmploymentType())
                .city(request.getCity())
                .isMetroCity(request.isMetroCity())
                .address(request.getAddress())
                .pincode(request.getPincode())
                .build();
        userProfileRepository.save(profile);
        savedUser.setProfile(profile);

        // 6. Record Audit Log
        recordAuditLog(savedUser, AuditActionType.USER_REGISTER, "User", savedUser.getId().toString(), httpRequest, "User successfully registered");

        // 7. Generate JWT token
        UserPrincipal principal = UserPrincipal.create(savedUser);
        String token = tokenProvider.generateTokenFromPrincipal(principal, tokenProvider.getExpirationMs());

        List<String> roles = principal.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toList());

        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresInMs(tokenProvider.getExpirationMs())
                .userId(savedUser.getId())
                .uuid(savedUser.getUuid())
                .email(savedUser.getEmail())
                .fullName(savedUser.getFullName())
                .roles(roles)
                .build();
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request, HttpServletRequest httpRequest) {
        String email = request.getEmail().toLowerCase().trim();
        log.info("Processing login attempt for email: {}", email);

        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(email, request.getPassword())
            );

            SecurityContextHolder.getContext().setAuthentication(authentication);
            UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();

            if (!principal.isActive()) {
                log.warn("Login rejected - Account is suspended: {}", email);
                throw new AccountSuspendedException("Your account has been deactivated. Please contact support.");
            }

            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));

            String token = tokenProvider.generateToken(authentication);

            recordAuditLog(user, AuditActionType.USER_LOGIN, "User", user.getId().toString(), httpRequest, "User login successful");

            List<String> roles = principal.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.toList());

            return AuthResponse.builder()
                    .accessToken(token)
                    .tokenType("Bearer")
                    .expiresInMs(tokenProvider.getExpirationMs())
                    .userId(principal.getId())
                    .uuid(principal.getUuid())
                    .email(principal.getEmail())
                    .fullName(principal.getFullName())
                    .roles(roles)
                    .build();

        } catch (BadCredentialsException ex) {
            log.warn("Login failed - Invalid credentials for email: {}", email);
            throw new InvalidCredentialsException("Invalid email or password");
        } catch (AuthenticationException ex) {
            log.warn("Authentication failed for email: {}: {}", email, ex.getMessage());
            throw new InvalidCredentialsException("Authentication failed: " + ex.getMessage());
        }
    }

    @Override
    @Transactional
    public void logout(UserPrincipal principal, HttpServletRequest httpRequest) {
        if (principal != null) {
            log.info("Processing logout for user: {}", principal.getEmail());
            User user = userRepository.findById(principal.getId()).orElse(null);
            if (user != null) {
                recordAuditLog(user, AuditActionType.USER_LOGOUT, "User", user.getId().toString(), httpRequest, "User logout successful");
            }
        }
        SecurityContextHolder.clearContext();
    }

    private void recordAuditLog(User user, AuditActionType action, String resource, String resourceId, HttpServletRequest request, String details) {
        String ipAddress = request != null ? request.getRemoteAddr() : "127.0.0.1";
        String userAgent = request != null ? request.getHeader("User-Agent") : "Unknown";

        AuditLog auditLog = AuditLog.builder()
                .user(user)
                .action(action)
                .resourceName(resource)
                .resourceId(resourceId)
                .ipAddress(ipAddress)
                .userAgent(userAgent)
                .details(details)
                .build();

        auditLogRepository.save(auditLog);
    }
}

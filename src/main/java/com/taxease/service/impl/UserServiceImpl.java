package com.taxease.service.impl;

import com.taxease.dto.request.ChangePasswordRequest;
import com.taxease.dto.request.UpdateProfileRequest;
import com.taxease.dto.response.UserProfileResponse;
import com.taxease.entity.AuditLog;
import com.taxease.entity.User;
import com.taxease.entity.UserProfile;
import com.taxease.entity.enums.AuditActionType;
import com.taxease.exception.BadRequestException;
import com.taxease.exception.InvalidCredentialsException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.AuditLogRepository;
import com.taxease.repository.UserProfileRepository;
import com.taxease.repository.UserRepository;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Production implementation of UserService.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final AuditLogRepository auditLogRepository;
    private final PasswordEncoder passwordEncoder;
    private final ResourceOwnershipGuard ownershipGuard;

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getMyProfile(UserPrincipal principal) {
        return getUserProfileById(principal.getId(), principal);
    }

    @Override
    @Transactional(readOnly = true)
    public UserProfileResponse getUserProfileById(Long userId, UserPrincipal principal) {
        // Enforce ownership: User can only view their own profile unless admin
        if (!ownershipGuard.isOwnerOrAdmin(userId, principal)) {
            ownershipGuard.verifyOwnership(userId, principal);
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        return mapToUserProfileResponse(user);
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request, UserPrincipal principal, HttpServletRequest httpRequest) {
        // Enforce strict ownership
        ownershipGuard.verifyOwnership(userId, principal);

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (request.getFullName() != null && !request.getFullName().isBlank()) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getPhoneNumber() != null) {
            user.setPhoneNumber(request.getPhoneNumber().trim());
        }

        UserProfile profile = user.getProfile();
        if (profile == null) {
            profile = UserProfile.builder().user(user).build();
            user.setProfile(profile);
        }

        if (request.getPanNumber() != null) {
            profile.setPanNumber(request.getPanNumber().toUpperCase().trim());
        }
        if (request.getDateOfBirth() != null) {
            profile.setDateOfBirth(request.getDateOfBirth());
        }
        if (request.getResidentialStatus() != null) {
            profile.setResidentialStatus(request.getResidentialStatus());
        }
        if (request.getAgeCategory() != null) {
            profile.setAgeCategory(request.getAgeCategory());
        }
        if (request.getEmploymentType() != null) {
            profile.setEmploymentType(request.getEmploymentType());
        }
        if (request.getCity() != null) {
            profile.setCity(request.getCity().trim());
        }
        if (request.getIsMetroCity() != null) {
            profile.setMetroCity(request.getIsMetroCity());
        }
        if (request.getAddress() != null) {
            profile.setAddress(request.getAddress().trim());
        }
        if (request.getPincode() != null) {
            profile.setPincode(request.getPincode().trim());
        }

        userProfileRepository.save(profile);
        User updatedUser = userRepository.save(user);

        recordAuditLog(updatedUser, AuditActionType.PROFILE_UPDATE, "UserProfile", profile.getId().toString(), httpRequest, "User profile updated");

        return mapToUserProfileResponse(updatedUser);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request, UserPrincipal principal, HttpServletRequest httpRequest) {
        // Enforce strict ownership
        ownershipGuard.verifyOwnership(userId, principal);

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new BadRequestException("New password and confirmation password do not match");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            log.warn("Password change failed - Invalid current password for user id: {}", userId);
            throw new InvalidCredentialsException("Current password is incorrect");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        recordAuditLog(user, AuditActionType.PASSWORD_CHANGE, "User", user.getId().toString(), httpRequest, "Password changed successfully");
        log.info("Password successfully changed for user id: {}", userId);
    }

    private UserProfileResponse mapToUserProfileResponse(User user) {
        List<String> roles = user.getUserRoles().stream()
                .map(ur -> ur.getRole().getName().name())
                .collect(Collectors.toList());

        UserProfile profile = user.getProfile();

        return UserProfileResponse.builder()
                .userId(user.getId())
                .uuid(user.getUuid())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .isActive(user.isActive())
                .isVerified(user.isVerified())
                .roles(roles)
                .panNumber(profile != null ? profile.getPanNumber() : null)
                .dateOfBirth(profile != null ? profile.getDateOfBirth() : null)
                .residentialStatus(profile != null ? profile.getResidentialStatus() : null)
                .ageCategory(profile != null ? profile.getAgeCategory() : null)
                .employmentType(profile != null ? profile.getEmploymentType() : null)
                .city(profile != null ? profile.getCity() : null)
                .isMetroCity(profile != null && profile.isMetroCity())
                .address(profile != null ? profile.getAddress() : null)
                .pincode(profile != null ? profile.getPincode() : null)
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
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

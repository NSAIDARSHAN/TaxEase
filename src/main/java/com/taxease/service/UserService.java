package com.taxease.service;

import com.taxease.dto.request.ChangePasswordRequest;
import com.taxease.dto.request.UpdateProfileRequest;
import com.taxease.dto.response.UserProfileResponse;
import com.taxease.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;

/**
 * User Service Interface for profile management, password updates, and user queries.
 */
public interface UserService {

    /**
     * Retrieves the profile of the currently authenticated user.
     */
    UserProfileResponse getMyProfile(UserPrincipal principal);

    /**
     * Retrieves user profile by ID with resource ownership verification.
     */
    UserProfileResponse getUserProfileById(Long userId, UserPrincipal principal);

    /**
     * Updates profile details for a user with resource ownership verification.
     */
    UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request, UserPrincipal principal, HttpServletRequest httpRequest);

    /**
     * Changes user password verifying old password and ownership.
     */
    void changePassword(Long userId, ChangePasswordRequest request, UserPrincipal principal, HttpServletRequest httpRequest);
}

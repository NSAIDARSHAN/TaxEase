package com.taxease.controller;

import com.taxease.dto.request.ChangePasswordRequest;
import com.taxease.dto.request.UpdateProfileRequest;
import com.taxease.dto.response.ApiResponse;
import com.taxease.dto.response.UserProfileResponse;
import com.taxease.security.UserPrincipal;
import com.taxease.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * User REST Controller for profile retrieval, profile updates, and password management.
 */
@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getMyProfile(
            @AuthenticationPrincipal UserPrincipal principal) {
        UserProfileResponse response = userService.getMyProfile(principal);
        return ResponseEntity.ok(ApiResponse.success(response, "Profile retrieved successfully"));
    }

    @PutMapping("/me")
    public ResponseEntity<ApiResponse<UserProfileResponse>> updateMyProfile(
            @Valid @RequestBody UpdateProfileRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {
        UserProfileResponse response = userService.updateProfile(principal.getId(), request, principal, httpRequest);
        return ResponseEntity.ok(ApiResponse.success(response, "Profile updated successfully"));
    }

    @PostMapping("/me/change-password")
    public ResponseEntity<ApiResponse<Void>> changePassword(
            @Valid @RequestBody ChangePasswordRequest request,
            @AuthenticationPrincipal UserPrincipal principal,
            HttpServletRequest httpRequest) {
        userService.changePassword(principal.getId(), request, principal, httpRequest);
        return ResponseEntity.ok(ApiResponse.success(null, "Password changed successfully"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or #id == principal.id")
    public ResponseEntity<ApiResponse<UserProfileResponse>> getUserProfileById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        UserProfileResponse response = userService.getUserProfileById(id, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "User profile retrieved successfully"));
    }
}

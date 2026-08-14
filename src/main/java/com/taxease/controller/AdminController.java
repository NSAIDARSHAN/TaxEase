package com.taxease.controller;

import com.taxease.dto.request.AdminUserStatusRequest;
import com.taxease.dto.response.AdminStatsResponse;
import com.taxease.dto.response.AdminUserSummaryResponse;
import com.taxease.dto.response.ApiResponse;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Admin Management REST Controller.
 * Protected strictly for ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<Page<AdminUserSummaryResponse>>> getAllUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction) {
        Sort sort = direction.equalsIgnoreCase("ASC") ? Sort.by(sortBy).ascending() : Sort.by(sortBy).descending();
        Pageable pageable = PageRequest.of(page, size, sort);
        Page<AdminUserSummaryResponse> users = adminService.getAllUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success(users, "Users retrieved successfully"));
    }

    @PatchMapping("/users/{id}/status")
    public ResponseEntity<ApiResponse<AdminUserSummaryResponse>> updateUserStatus(
            @PathVariable Long id,
            @Valid @RequestBody AdminUserStatusRequest request,
            @AuthenticationPrincipal UserPrincipal adminPrincipal,
            HttpServletRequest httpRequest) {
        AdminUserSummaryResponse response = adminService.updateUserStatus(id, request, adminPrincipal, httpRequest);
        return ResponseEntity.ok(ApiResponse.success(response, "User status updated successfully"));
    }

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<AdminStatsResponse>> getSystemStats() {
        AdminStatsResponse stats = adminService.getSystemStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "System statistics retrieved successfully"));
    }

    @GetMapping("/activity")
    public ResponseEntity<ApiResponse<java.util.List<com.taxease.dto.response.AuditLogResponse>>> getRecentActivity() {
        java.util.List<com.taxease.dto.response.AuditLogResponse> logs = adminService.getRecentAuditLogs();
        return ResponseEntity.ok(ApiResponse.success(logs, "Administrative audit logs retrieved successfully"));
    }
}

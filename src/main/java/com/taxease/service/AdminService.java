package com.taxease.service;

import com.taxease.dto.request.AdminUserStatusRequest;
import com.taxease.dto.response.AdminStatsResponse;
import com.taxease.dto.response.AdminUserSummaryResponse;
import com.taxease.dto.response.AuditLogResponse;
import com.taxease.security.UserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Admin Management Service Interface for administrative actions and system metrics.
 */
public interface AdminService {

    Page<AdminUserSummaryResponse> getAllUsers(Pageable pageable);

    AdminUserSummaryResponse updateUserStatus(Long userId, AdminUserStatusRequest request, UserPrincipal adminPrincipal, HttpServletRequest httpRequest);

    AdminStatsResponse getSystemStats();

    List<AuditLogResponse> getRecentAuditLogs();
}

package com.taxease.service.impl;

import com.taxease.dto.request.AdminUserStatusRequest;
import com.taxease.dto.response.AdminStatsResponse;
import com.taxease.dto.response.AdminUserSummaryResponse;
import com.taxease.entity.AuditLog;
import com.taxease.entity.User;
import com.taxease.entity.UserProfile;
import com.taxease.entity.enums.AuditActionType;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Production implementation of AdminService.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminServiceImpl implements AdminService {

    private final UserRepository userRepository;
    private final TaxCalculationRepository taxCalculationRepository;
    private final DocumentRepository documentRepository;
    private final AIConversationRepository aiConversationRepository;
    private final AuditLogRepository auditLogRepository;

    @Override
    @Transactional(readOnly = true)
    public Page<AdminUserSummaryResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable).map(this::mapToAdminUserSummaryResponse);
    }

    @Override
    @Transactional
    public AdminUserSummaryResponse updateUserStatus(Long userId, AdminUserStatusRequest request, UserPrincipal adminPrincipal, HttpServletRequest httpRequest) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + userId));

        user.setActive(request.getActive());
        User updatedUser = userRepository.save(user);

        String details = "Admin " + adminPrincipal.getEmail() + " set user " + user.getEmail() + " active status to " + request.getActive();
        if (request.getReason() != null) {
            details += ". Reason: " + request.getReason();
        }

        User adminUser = userRepository.findById(adminPrincipal.getId()).orElse(null);
        recordAuditLog(adminUser, AuditActionType.ADMIN_USER_STATUS_CHANGE, "User", user.getId().toString(), httpRequest, details);
        log.info("Admin updated user status: userId={}, active={}", userId, request.getActive());

        return mapToAdminUserSummaryResponse(updatedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStatsResponse getSystemStats() {
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.findAll().stream().filter(User::isActive).count();
        long totalTaxCalculations = taxCalculationRepository.count();
        long totalDocuments = documentRepository.count();
        long totalAIConversations = aiConversationRepository.count();

        Map<String, Long> calculationsByRegime = new HashMap<>();
        taxCalculationRepository.findAll().forEach(calc -> {
            if (calc.getTaxRegime() != null) {
                String regimeName = calc.getTaxRegime().getRegimeCode().name();
                calculationsByRegime.put(regimeName, calculationsByRegime.getOrDefault(regimeName, 0L) + 1);
            }
        });

        Map<String, Long> usersByEmploymentType = new HashMap<>();
        userRepository.findAll().forEach(u -> {
            if (u.getProfile() != null && u.getProfile().getEmploymentType() != null) {
                String empType = u.getProfile().getEmploymentType().name();
                usersByEmploymentType.put(empType, usersByEmploymentType.getOrDefault(empType, 0L) + 1);
            }
        });

        return AdminStatsResponse.builder()
                .totalUsers(totalUsers)
                .activeUsers(activeUsers)
                .totalTaxCalculations(totalTaxCalculations)
                .totalDocumentsUploaded(totalDocuments)
                .totalAIInteractions(totalAIConversations)
                .averageGrossSalary(BigDecimal.ZERO)
                .averageTaxCalculated(BigDecimal.ZERO)
                .calculationsByRegime(calculationsByRegime)
                .usersByEmploymentType(usersByEmploymentType)
                .build();
    }

    private AdminUserSummaryResponse mapToAdminUserSummaryResponse(User user) {
        List<String> roles = user.getUserRoles().stream()
                .map(ur -> ur.getRole().getName().name())
                .collect(Collectors.toList());

        UserProfile profile = user.getProfile();

        return AdminUserSummaryResponse.builder()
                .id(user.getId())
                .uuid(user.getUuid())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .phoneNumber(user.getPhoneNumber())
                .isActive(user.isActive())
                .isVerified(user.isVerified())
                .roles(roles)
                .panNumber(profile != null ? profile.getPanNumber() : null)
                .city(profile != null ? profile.getCity() : null)
                .totalCalculations(user.getTaxCalculations() != null ? user.getTaxCalculations().size() : 0)
                .totalDocuments(user.getDocuments() != null ? user.getDocuments().size() : 0)
                .createdAt(user.getCreatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLogResponse> getRecentAuditLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(log -> AuditLogResponse.builder()
                        .id(log.getId())
                        .userEmail(log.getUser() != null ? log.getUser().getEmail() : "SYSTEM")
                        .action(log.getAction())
                        .resourceName(log.getResourceName())
                        .resourceId(log.getResourceId())
                        .ipAddress(log.getIpAddress())
                        .userAgent(log.getUserAgent())
                        .details(log.getDetails())
                        .createdAt(log.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    private void recordAuditLog(User adminUser, AuditActionType action, String resource, String resourceId, HttpServletRequest request, String details) {
        String ipAddress = request != null ? request.getRemoteAddr() : "127.0.0.1";
        String userAgent = request != null ? request.getHeader("User-Agent") : "Unknown";

        AuditLog auditLog = AuditLog.builder()
                .user(adminUser)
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

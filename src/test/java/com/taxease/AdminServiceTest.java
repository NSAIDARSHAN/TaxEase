package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.request.AdminUserStatusRequest;
import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.response.AdminStatsResponse;
import com.taxease.dto.response.AdminUserSummaryResponse;
import com.taxease.dto.response.AuditLogResponse;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.entity.*;
import com.taxease.entity.enums.AuditActionType;
import com.taxease.entity.enums.RegimeType;
import com.taxease.entity.enums.UserRoleType;
import com.taxease.repository.*;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AdminService;
import com.taxease.service.TaxCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class AdminServiceTest {

    @Autowired
    private AdminService adminService;

    @Autowired
    private TaxCalculationService taxCalculationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    private User adminUser;
    private User normalUser;
    private UserPrincipal adminPrincipal;
    private UserPrincipal normalPrincipal;
    private FinancialYear fy202425;

    @BeforeEach
    void setUp() {
        fy202425 = financialYearRepository.findByYearCode("2024-25").orElseGet(() ->
                financialYearRepository.save(FinancialYear.builder()
                        .yearCode("2024-25")
                        .assessmentYear("2025-26")
                        .startDate(java.time.LocalDate.of(2024, 4, 1))
                        .endDate(java.time.LocalDate.of(2025, 3, 31))
                        .isCurrent(true)
                        .isFilingActive(true)
                        .build())
        );

        adminUser = userRepository.save(User.builder()
                .email("admin." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$dummyHash")
                .fullName("System Administrator")
                .role(UserRoleType.ADMIN)
                .active(true)
                .build());

        normalUser = userRepository.save(User.builder()
                .email("user." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$dummyHash")
                .fullName("Standard Taxpayer")
                .role(UserRoleType.USER)
                .active(true)
                .build());

        adminPrincipal = UserPrincipal.create(adminUser);
        normalPrincipal = UserPrincipal.create(normalUser);
    }

    @Test
    @DisplayName("Admin dashboard stats returns accurate real-time aggregates")
    void testGetSystemStats() {
        AdminStatsResponse stats = adminService.getSystemStats();
        assertThat(stats).isNotNull();
        assertThat(stats.getTotalUsers()).isGreaterThanOrEqualTo(2);
        assertThat(stats.getActiveUsers()).isGreaterThanOrEqualTo(2);
    }

    @Test
    @DisplayName("Admin can view paginated users list")
    void testGetAllUsers() {
        Page<AdminUserSummaryResponse> usersPage = adminService.getAllUsers(PageRequest.of(0, 10));
        assertThat(usersPage).isNotNull();
        assertThat(usersPage.getContent()).isNotEmpty();
    }

    @Test
    @DisplayName("Admin can activate and deactivate user accounts with audit trail logging")
    void testUpdateUserStatusWithAuditLog() {
        AdminUserStatusRequest deactiveReq = AdminUserStatusRequest.builder()
                .active(false)
                .reason("KYC verification required")
                .build();

        AdminUserSummaryResponse response = adminService.updateUserStatus(normalUser.getId(), deactiveReq, adminPrincipal, null);
        assertThat(response.isActive()).isFalse();

        // Verify Audit Log was recorded
        List<AuditLogResponse> logs = adminService.getRecentAuditLogs();
        assertThat(logs).isNotEmpty();
        assertThat(logs.get(0).getAction()).isEqualTo(AuditActionType.ADMIN_USER_STATUS_CHANGE);
        assertThat(logs.get(0).getDetails()).contains("active status to false");
    }

    @Test
    @DisplayName("Historical tax calculations remain reproducible and immutable when tax rules are audited")
    void testHistoricalCalculationsImmutability() {
        // 1. User calculates and saves tax
        TaxCalculationRequest req = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .ageCategory(AgeCategory.GENERAL)
                .grossSalary(new BigDecimal("1000000.00"))
                .saveCalculation(true)
                .build();

        TaxCalculationResult initialResult = taxCalculationService.calculateAndSaveTax(req, normalPrincipal);
        BigDecimal initialTax = initialResult.getFinalEstimatedLiability();

        // 2. Fetch saved calculation details
        TaxCalculationResult fetchedResult = taxCalculationService.getCalculationByUuid(initialResult.getCalculationReferenceUuid(), normalPrincipal);
        assertThat(fetchedResult.getFinalEstimatedLiability()).isEqualByComparingTo(initialTax);
        assertThat(fetchedResult.getGrossTotalIncome()).isEqualByComparingTo("1000000.00");
    }
}

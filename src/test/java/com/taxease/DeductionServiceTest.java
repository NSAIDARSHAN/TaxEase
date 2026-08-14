package com.taxease;

import com.taxease.dto.request.CreateDeductionRequest;
import com.taxease.dto.response.DeductionResponse;
import com.taxease.dto.response.DeductionSummaryResponse;
import com.taxease.entity.*;
import com.taxease.entity.enums.ApplicableRegime;
import com.taxease.entity.enums.DeductionStatus;
import com.taxease.exception.ResourceForbiddenException;
import com.taxease.repository.*;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.DeductionEligibilityService;
import com.taxease.service.impl.DeductionEligibilityServiceImpl;
import com.taxease.service.impl.DeductionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DeductionServiceTest {

    @Mock
    private DeductionRepository deductionRepository;

    @Mock
    private DeductionCategoryRepository deductionCategoryRepository;

    @Mock
    private FinancialYearRepository financialYearRepository;

    @Mock
    private DocumentRepository documentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private TaxRuleRepository taxRuleRepository;

    @Spy
    private ResourceOwnershipGuard ownershipGuard;

    private DeductionEligibilityService eligibilityService;
    private DeductionServiceImpl deductionService;

    private User user;
    private User otherUser;
    private UserPrincipal principal;
    private FinancialYear fy;
    private DeductionCategory sec80C;
    private DeductionCategory sec80E;

    @BeforeEach
    void setUp() {
        user = User.builder().id(10L).email("user@taxease.com").fullName("Test User").build();
        otherUser = User.builder().id(20L).email("other@taxease.com").fullName("Other User").build();

        principal = UserPrincipal.builder()
                .id(10L)
                .email("user@taxease.com")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();

        fy = FinancialYear.builder().id(1L).yearCode("2024-25").assessmentYear("2025-26").build();

        sec80C = DeductionCategory.builder()
                .id(1L)
                .sectionCode("SEC_80C")
                .sectionName("Section 80C")
                .maxLimit(new BigDecimal("150000.00"))
                .applicableRegime(ApplicableRegime.OLD_ONLY)
                .build();

        sec80E = DeductionCategory.builder()
                .id(2L)
                .sectionCode("SEC_80E")
                .sectionName("Section 80E")
                .maxLimit(null) // No upper limit
                .applicableRegime(ApplicableRegime.OLD_ONLY)
                .build();

        eligibilityService = new DeductionEligibilityServiceImpl(deductionCategoryRepository, taxRuleRepository);
        deductionService = new DeductionServiceImpl(
                deductionRepository,
                deductionCategoryRepository,
                financialYearRepository,
                documentRepository,
                userRepository,
                eligibilityService,
                ownershipGuard
        );
    }

    @Test
    @DisplayName("Declaring ₹1,80,000 under Section 80C should be capped at ₹1,50,000 eligible")
    void testSingleDeductionCappingAtStatutoryLimit() {
        CreateDeductionRequest request = CreateDeductionRequest.builder()
                .financialYear("2024-25")
                .categoryId(1L)
                .investmentName("HDFC Life Insurance")
                .declaredAmount(new BigDecimal("180000.00"))
                .investmentDate(LocalDate.of(2024, 8, 1))
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(deductionCategoryRepository.findById(1L)).thenReturn(Optional.of(sec80C));
        when(deductionCategoryRepository.findBySectionCode("SEC_80C")).thenReturn(Optional.of(sec80C));
        when(deductionRepository.findByUserAndFinancialYear(user, fy)).thenReturn(Collections.emptyList());

        when(deductionRepository.save(any(Deduction.class))).thenAnswer(invocation -> {
            Deduction d = invocation.getArgument(0);
            d.setId(501L);
            return d;
        });

        DeductionResponse response = deductionService.createDeduction(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.getDeclaredAmount()).isEqualByComparingTo("180000.00");
        assertThat(response.getEligibleAmount()).isEqualByComparingTo("150000.00");
    }

    @Test
    @DisplayName("Declaring uncapped Section 80E interest ₹85,000 should give full ₹85,000 eligibility")
    void testUncappedDeductionEligibility() {
        CreateDeductionRequest request = CreateDeductionRequest.builder()
                .financialYear("2024-25")
                .categoryId(2L)
                .investmentName("SBI Education Loan Interest")
                .declaredAmount(new BigDecimal("85000.00"))
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(deductionCategoryRepository.findById(2L)).thenReturn(Optional.of(sec80E));
        when(deductionCategoryRepository.findBySectionCode("SEC_80E")).thenReturn(Optional.of(sec80E));
        when(deductionRepository.findByUserAndFinancialYear(user, fy)).thenReturn(Collections.emptyList());

        when(deductionRepository.save(any(Deduction.class))).thenAnswer(invocation -> {
            Deduction d = invocation.getArgument(0);
            d.setId(502L);
            return d;
        });

        DeductionResponse response = deductionService.createDeduction(request, principal);

        assertThat(response).isNotNull();
        assertThat(response.getDeclaredAmount()).isEqualByComparingTo("85000.00");
        assertThat(response.getEligibleAmount()).isEqualByComparingTo("85000.00");
    }

    @Test
    @DisplayName("Should throw ResourceForbiddenException when user attempts to access another user's deduction")
    void testGetDeductionForbidden() {
        Deduction otherDeduction = Deduction.builder()
                .id(700L)
                .user(otherUser)
                .financialYear(fy)
                .deductionCategory(sec80C)
                .investmentName("Other's PPF")
                .declaredAmount(new BigDecimal("50000.00"))
                .build();

        when(deductionRepository.findById(700L)).thenReturn(Optional.of(otherDeduction));

        assertThatThrownBy(() -> deductionService.getDeductionById(700L, principal))
                .isInstanceOf(ResourceForbiddenException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    @DisplayName("Should calculate deduction summary with accurate declared, eligible, and disallowed totals")
    void testGetDeductionSummary() {
        Deduction d1 = Deduction.builder()
                .id(1L)
                .user(user)
                .financialYear(fy)
                .deductionCategory(sec80C)
                .investmentName("PPF")
                .declaredAmount(new BigDecimal("100000.00"))
                .eligibleAmount(new BigDecimal("100000.00"))
                .status(DeductionStatus.DECLARED)
                .build();

        Deduction d2 = Deduction.builder()
                .id(2L)
                .user(user)
                .financialYear(fy)
                .deductionCategory(sec80C)
                .investmentName("ELSS Mutual Fund")
                .declaredAmount(new BigDecimal("80000.00"))
                .eligibleAmount(new BigDecimal("50000.00")) // Capped at remaining 50k
                .status(DeductionStatus.DECLARED)
                .build();

        when(userRepository.findById(10L)).thenReturn(Optional.of(user));
        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(deductionRepository.findByUserAndFinancialYear(user, fy)).thenReturn(Arrays.asList(d1, d2));
        when(deductionCategoryRepository.findBySectionCode("SEC_80C")).thenReturn(Optional.of(sec80C));

        DeductionSummaryResponse summary = deductionService.getDeductionSummary("2024-25", principal);

        assertThat(summary).isNotNull();
        assertThat(summary.getTotalDeclaredAmount()).isEqualByComparingTo("180000.00");
        assertThat(summary.getTotalEligibleAmount()).isEqualByComparingTo("150000.00");
        assertThat(summary.getTotalDisallowedAmount()).isEqualByComparingTo("30000.00");
        assertThat(summary.getTotalDeductionEntries()).isEqualTo(2);
    }
}

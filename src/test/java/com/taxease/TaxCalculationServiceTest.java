package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.FinancialYear as FinancialYearEnum;
import com.taxease.dto.enums.TaxRegime as TaxRegimeEnum;
import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.engine.TaxCalculationEngine;
import com.taxease.engine.model.CalculationBreakdown;
import com.taxease.engine.model.CalculationInput;
import com.taxease.engine.model.DeductionBreakdown;
import com.taxease.engine.model.EngineTaxResult;
import com.taxease.entity.*;
import com.taxease.entity.enums.AuditActionType;
import com.taxease.entity.enums.RegimeType;
import com.taxease.exception.BadRequestException;
import com.taxease.exception.ResourceForbiddenException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.impl.TaxCalculationServiceImpl;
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
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaxCalculationServiceTest {

    @Mock
    private TaxCalculationEngine calculationEngine;

    @Mock
    private TaxCalculationRepository taxCalculationRepository;

    @Mock
    private FinancialYearRepository financialYearRepository;

    @Mock
    private TaxRegimeRepository taxRegimeRepository;

    @Mock
    private TaxComponentRepository taxComponentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AuditLogRepository auditLogRepository;

    @Spy
    private ResourceOwnershipGuard ownershipGuard;

    @InjectMocks
    private TaxCalculationServiceImpl calculationService;

    private User user;
    private User otherUser;
    private UserPrincipal principal;
    private FinancialYear fy;
    private TaxRegime newRegime;
    private EngineTaxResult mockEngineResult;

    @BeforeEach
    void setUp() {
        user = User.builder().id(100L).email("taxpayer@taxease.com").fullName("Taxpayer One").build();
        otherUser = User.builder().id(200L).email("other@taxease.com").fullName("Taxpayer Two").build();

        principal = UserPrincipal.builder()
                .id(100L)
                .email("taxpayer@taxease.com")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();

        fy = FinancialYear.builder().id(1L).yearCode("2024-25").assessmentYear("2025-26").build();
        newRegime = TaxRegime.builder().id(1L).regimeCode(RegimeType.NEW_REGIME).name("New Tax Regime").build();

        List<CalculationBreakdown> slabs = Collections.singletonList(
                new CalculationBreakdown("₹3,00,001 to ₹7,00,000", new BigDecimal("5.00"), new BigDecimal("400000.00"), new BigDecimal("20000.00"))
        );

        mockEngineResult = EngineTaxResult.builder()
                .regime(TaxRegimeEnum.NEW_REGIME)
                .financialYear(FinancialYearEnum.FY_2024_25)
                .grossIncome(new BigDecimal("1000000.00"))
                .standardDeduction(new BigDecimal("75000.00"))
                .totalExemptions(BigDecimal.ZERO)
                .totalDeductions(BigDecimal.ZERO)
                .netTaxableIncome(new BigDecimal("925000.00"))
                .grossTaxBeforeRebate(new BigDecimal("52500.00"))
                .rebate87A(BigDecimal.ZERO)
                .taxAfterRebate(new BigDecimal("52500.00"))
                .surcharge(BigDecimal.ZERO)
                .marginalRelief(BigDecimal.ZERO)
                .healthAndEducationCess(new BigDecimal("2100.00"))
                .totalTaxPayable(new BigDecimal("54600.00"))
                .effectiveTaxRatePercentage(new BigDecimal("5.46"))
                .slabBreakdowns(slabs)
                .deductionBreakdowns(Collections.emptyList())
                .calculationAuditNotes(Arrays.asList("Gross Income computed", "Standard deduction applied", "Slabs executed"))
                .build();
    }

    @Test
    @DisplayName("Should successfully calculate tax and persist calculation details")
    void testCalculateAndSaveTaxSuccess() {
        TaxCalculationRequest request = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .grossSalary(new BigDecimal("1000000.00"))
                .saveCalculation(true)
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(taxRegimeRepository.findByRegimeCode(RegimeType.NEW_REGIME)).thenReturn(Optional.of(newRegime));
        when(calculationEngine.calculateTax(any(CalculationInput.class))).thenReturn(mockEngineResult);
        when(userRepository.findById(100L)).thenReturn(Optional.of(user));

        when(taxCalculationRepository.save(any(TaxCalculation.class))).thenAnswer(invocation -> {
            TaxCalculation calc = invocation.getArgument(0);
            calc.setId(555L);
            calc.setCreatedAt(LocalDateTime.now());
            return calc;
        });

        TaxCalculationResult result = calculationService.calculateAndSaveTax(request, principal);

        assertThat(result).isNotNull();
        assertThat(result.getCalculationId()).isEqualTo(555L);
        assertThat(result.getTotalIncome()).isEqualByComparingTo("1000000.00");
        assertThat(result.getStandardDeduction()).isEqualByComparingTo("75000.00");
        assertThat(result.getTaxableIncome()).isEqualByComparingTo("925000.00");
        assertThat(result.getFinalEstimatedLiability()).isEqualByComparingTo("54600.00");

        verify(taxCalculationRepository, times(1)).save(any(TaxCalculation.class));
        verify(auditLogRepository, times(1)).save(any(AuditLog.class));
    }

    @Test
    @DisplayName("Should throw BadRequestException when income is negative")
    void testNegativeIncomeThrowsBadRequestException() {
        TaxCalculationRequest request = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .grossSalary(new BigDecimal("-5000.00"))
                .build();

        assertThatThrownBy(() -> calculationService.calculateAndSaveTax(request, principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be negative");

        verify(calculationEngine, never()).calculateTax(any());
    }

    @Test
    @DisplayName("Should throw BadRequestException when deduction is negative")
    void testNegativeDeductionThrowsBadRequestException() {
        TaxCalculationRequest request = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.OLD_REGIME)
                .grossSalary(new BigDecimal("800000.00"))
                .section80C(new BigDecimal("-10000.00"))
                .build();

        assertThatThrownBy(() -> calculationService.calculateAndSaveTax(request, principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be negative");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when financial year is invalid")
    void testInvalidFinancialYearThrowsResourceNotFoundException() {
        TaxCalculationRequest request = TaxCalculationRequest.builder()
                .financialYear("1999-00")
                .regime(RegimeType.NEW_REGIME)
                .grossSalary(new BigDecimal("600000.00"))
                .build();

        when(financialYearRepository.findByYearCode("1999-00")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> calculationService.calculateAndSaveTax(request, principal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Financial year not found");
    }

    @Test
    @DisplayName("Should throw ResourceForbiddenException when user attempts to access another user's calculation record")
    void testResourceOwnershipCheckOnGetCalculationById() {
        TaxCalculation otherCalc = TaxCalculation.builder()
                .id(777L)
                .user(otherUser)
                .financialYear(fy)
                .taxRegime(newRegime)
                .build();

        when(taxCalculationRepository.findById(777L)).thenReturn(Optional.of(otherCalc));

        assertThatThrownBy(() -> calculationService.getCalculationById(777L, principal))
                .isInstanceOf(ResourceForbiddenException.class)
                .hasMessageContaining("Access denied");
    }

    @Test
    @DisplayName("Anonymous user can calculate tax without persistence")
    void testAnonymousCalculationWithoutPersistence() {
        TaxCalculationRequest request = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .grossSalary(new BigDecimal("1000000.00"))
                .saveCalculation(false)
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy));
        when(taxRegimeRepository.findByRegimeCode(RegimeType.NEW_REGIME)).thenReturn(Optional.of(newRegime));
        when(calculationEngine.calculateTax(any(CalculationInput.class))).thenReturn(mockEngineResult);

        TaxCalculationResult result = calculationService.calculateAndSaveTax(request, null);

        assertThat(result).isNotNull();
        assertThat(result.getCalculationId()).isNull();
        assertThat(result.getFinalEstimatedLiability()).isEqualByComparingTo("54600.00");
        verify(taxCalculationRepository, never()).save(any());
    }
}

package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.request.TaxCompareRequest;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.dto.response.TaxComparisonResult;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.enums.RegimeType;
import com.taxease.exception.BadRequestException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.FinancialYearRepository;
import com.taxease.security.UserPrincipal;
import com.taxease.service.TaxCalculationService;
import com.taxease.service.impl.TaxComparisonServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TaxComparisonServiceTest {

    @Mock
    private TaxCalculationService calculationService;

    @Mock
    private FinancialYearRepository financialYearRepository;

    @InjectMocks
    private TaxComparisonServiceImpl comparisonService;

    private FinancialYear fy2425;
    private UserPrincipal principal;

    @BeforeEach
    void setUp() {
        fy2425 = FinancialYear.builder().id(1L).yearCode("2024-25").assessmentYear("2025-26").build();

        principal = UserPrincipal.builder()
                .id(100L)
                .email("taxpayer@taxease.com")
                .authorities(Collections.singletonList(new SimpleGrantedAuthority("ROLE_USER")))
                .build();
    }

    @Test
    @DisplayName("Should recommend New Tax Regime when deductions are minimal")
    void testNewRegimeWinsWhenDeductionsAreLow() {
        TaxCompareRequest request = TaxCompareRequest.builder()
                .financialYear("2024-25")
                .grossSalary(new BigDecimal("1275000.00"))
                .section80C(new BigDecimal("20000.00"))
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy2425));

        TaxCalculationResult newRegimeResult = TaxCalculationResult.builder()
                .selectedRegime(RegimeType.NEW_REGIME)
                .totalIncome(new BigDecimal("1275000.00"))
                .netTaxableIncome(new BigDecimal("1200000.00"))
                .finalEstimatedLiability(new BigDecimal("83200.00"))
                .build();

        TaxCalculationResult oldRegimeResult = TaxCalculationResult.builder()
                .selectedRegime(RegimeType.OLD_REGIME)
                .totalIncome(new BigDecimal("1275000.00"))
                .netTaxableIncome(new BigDecimal("1205000.00"))
                .finalEstimatedLiability(new BigDecimal("178360.00"))
                .build();

        when(calculationService.calculateAndSaveTax(any(TaxCalculationRequest.class), eq(principal)))
                .thenReturn(newRegimeResult)
                .thenReturn(oldRegimeResult);

        TaxComparisonResult result = comparisonService.compareRegimes(request, principal);

        assertThat(result).isNotNull();
        assertThat(result.getRecommendedRegime()).isEqualTo(RegimeType.NEW_REGIME);
        assertThat(result.isEqual()).isFalse();
        assertThat(result.getDifferenceAmount()).isEqualByComparingTo("95160.00");
        assertThat(result.getTaxSavings()).isEqualByComparingTo("95160.00");
        assertThat(result.getRecommendationMessage()).contains("New Tax Regime is estimated to save");
        assertThat(result.getDisclaimer()).contains("not constitute formal legal or professional tax advice");
    }

    @Test
    @DisplayName("Should recommend Old Tax Regime when taxpayer has heavy deductions and exemptions")
    void testOldRegimeWinsWhenDeductionsAreHeavy() {
        TaxCompareRequest request = TaxCompareRequest.builder()
                .financialYear("2024-25")
                .grossSalary(new BigDecimal("1500000.00"))
                .basicSalary(new BigDecimal("700000.00"))
                .hraReceived(new BigDecimal("250000.00"))
                .rentPaid(new BigDecimal("240000.00"))
                .section80C(new BigDecimal("150000.00"))
                .section80CCD1B(new BigDecimal("50000.00"))
                .section80D(new BigDecimal("50000.00"))
                .homeLoanInterest24B(new BigDecimal("200000.00"))
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy2425));

        TaxCalculationResult newRegimeResult = TaxCalculationResult.builder()
                .selectedRegime(RegimeType.NEW_REGIME)
                .totalIncome(new BigDecimal("1500000.00"))
                .finalEstimatedLiability(new BigDecimal("130000.00"))
                .build();

        TaxCalculationResult oldRegimeResult = TaxCalculationResult.builder()
                .selectedRegime(RegimeType.OLD_REGIME)
                .totalIncome(new BigDecimal("1500000.00"))
                .finalEstimatedLiability(new BigDecimal("88400.00"))
                .build();

        when(calculationService.calculateAndSaveTax(any(TaxCalculationRequest.class), eq(principal)))
                .thenReturn(newRegimeResult)
                .thenReturn(oldRegimeResult);

        TaxComparisonResult result = comparisonService.compareRegimes(request, principal);

        assertThat(result).isNotNull();
        assertThat(result.getRecommendedRegime()).isEqualTo(RegimeType.OLD_REGIME);
        assertThat(result.isEqual()).isFalse();
        assertThat(result.getDifferenceAmount()).isEqualByComparingTo("41600.00");
        assertThat(result.getTaxSavings()).isEqualByComparingTo("41600.00");
        assertThat(result.getRecommendationMessage()).contains("Old Tax Regime is estimated to save");
    }

    @Test
    @DisplayName("Should detect equal tax liability when both regimes yield ₹0")
    void testEqualLiabilityWhenIncomeIsBelowExemptionThreshold() {
        TaxCompareRequest request = TaxCompareRequest.builder()
                .financialYear("2024-25")
                .grossSalary(new BigDecimal("250000.00"))
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy2425));

        TaxCalculationResult newRegimeResult = TaxCalculationResult.builder()
                .selectedRegime(RegimeType.NEW_REGIME)
                .totalIncome(new BigDecimal("250000.00"))
                .finalEstimatedLiability(BigDecimal.ZERO)
                .build();

        TaxCalculationResult oldRegimeResult = TaxCalculationResult.builder()
                .selectedRegime(RegimeType.OLD_REGIME)
                .totalIncome(new BigDecimal("250000.00"))
                .finalEstimatedLiability(BigDecimal.ZERO)
                .build();

        when(calculationService.calculateAndSaveTax(any(TaxCalculationRequest.class), eq(principal)))
                .thenReturn(newRegimeResult)
                .thenReturn(oldRegimeResult);

        TaxComparisonResult result = comparisonService.compareRegimes(request, principal);

        assertThat(result).isNotNull();
        assertThat(result.isEqual()).isTrue();
        assertThat(result.getRecommendedRegime()).isNull();
        assertThat(result.getDifferenceAmount()).isEqualByComparingTo("0.00");
        assertThat(result.getTaxSavings()).isEqualByComparingTo("0.00");
        assertThat(result.getRecommendationMessage()).contains("exact same estimated tax liability");
    }

    @Test
    @DisplayName("Should throw BadRequestException when income is negative")
    void testNegativeIncomeThrowsBadRequestException() {
        TaxCompareRequest request = TaxCompareRequest.builder()
                .financialYear("2024-25")
                .grossSalary(new BigDecimal("-10000.00"))
                .build();

        assertThatThrownBy(() -> comparisonService.compareRegimes(request, principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be negative");

        verify(calculationService, never()).calculateAndSaveTax(any(), any());
    }

    @Test
    @DisplayName("Should throw BadRequestException when deduction is negative")
    void testNegativeDeductionThrowsBadRequestException() {
        TaxCompareRequest request = TaxCompareRequest.builder()
                .financialYear("2024-25")
                .grossSalary(new BigDecimal("600000.00"))
                .section80C(new BigDecimal("-5000.00"))
                .build();

        assertThatThrownBy(() -> comparisonService.compareRegimes(request, principal))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be negative");
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when financial year does not exist")
    void testInvalidFinancialYearThrowsResourceNotFoundException() {
        TaxCompareRequest request = TaxCompareRequest.builder()
                .financialYear("1980-81")
                .grossSalary(new BigDecimal("500000.00"))
                .build();

        when(financialYearRepository.findByYearCode("1980-81")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> comparisonService.compareRegimes(request, principal))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Financial year not found");
    }
}

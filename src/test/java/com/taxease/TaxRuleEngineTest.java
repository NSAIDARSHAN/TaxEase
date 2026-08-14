package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.FinancialYear as FinancialYearEnum;
import com.taxease.dto.enums.TaxRegime as TaxRegimeEnum;
import com.taxease.engine.TaxCalculationEngine;
import com.taxease.engine.calculator.CessCalculator;
import com.taxease.engine.calculator.HraExemptionCalculator;
import com.taxease.engine.calculator.Rebate87ACalculator;
import com.taxease.engine.calculator.SurchargeCalculator;
import com.taxease.engine.model.CalculationInput;
import com.taxease.engine.model.EngineTaxResult;
import com.taxease.entity.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaxRuleEngineTest {

    @Mock
    private FinancialYearRepository financialYearRepository;

    @Mock
    private TaxRegimeRepository taxRegimeRepository;

    @Mock
    private TaxSlabRepository taxSlabRepository;

    @Mock
    private TaxRuleRepository taxRuleRepository;

    @Mock
    private DeductionRuleRepository deductionRuleRepository;

    @Spy
    private HraExemptionCalculator hraCalculator = new HraExemptionCalculator();

    @Spy
    private Rebate87ACalculator rebateCalculator = new Rebate87ACalculator();

    @Spy
    private SurchargeCalculator surchargeCalculator = new SurchargeCalculator();

    @Spy
    private CessCalculator cessCalculator = new CessCalculator();

    @InjectMocks
    private TaxCalculationEngine taxCalculationEngine;

    private FinancialYear fy2425;
    private TaxRegime newRegime;
    private TaxRegime oldRegime;
    private List<TaxSlab> newRegimeSlabs;
    private List<TaxSlab> oldRegimeSlabs;
    private List<TaxSlab> seniorOldRegimeSlabs;

    @BeforeEach
    void setUp() {
        fy2425 = FinancialYear.builder().id(1L).yearCode("2024-25").assessmentYear("2025-26").build();
        newRegime = TaxRegime.builder().id(1L).regimeCode(RegimeType.NEW_REGIME).name("New Tax Regime").build();
        oldRegime = TaxRegime.builder().id(2L).regimeCode(RegimeType.OLD_REGIME).name("Old Tax Regime").build();

        // FY 2024-25 New Regime Slabs (Budget 2024)
        newRegimeSlabs = Arrays.asList(
                createSlab(1L, fy2425, newRegime, AgeCategory.GENERAL, new BigDecimal("0.00"), new BigDecimal("300000.00"), new BigDecimal("0.00"), 1),
                createSlab(2L, fy2425, newRegime, AgeCategory.GENERAL, new BigDecimal("300000.01"), new BigDecimal("700000.00"), new BigDecimal("5.00"), 2),
                createSlab(3L, fy2425, newRegime, AgeCategory.GENERAL, new BigDecimal("700000.01"), new BigDecimal("1000000.00"), new BigDecimal("10.00"), 3),
                createSlab(4L, fy2425, newRegime, AgeCategory.GENERAL, new BigDecimal("1000000.01"), new BigDecimal("1200000.00"), new BigDecimal("15.00"), 4),
                createSlab(5L, fy2425, newRegime, AgeCategory.GENERAL, new BigDecimal("1200000.01"), new BigDecimal("1500000.00"), new BigDecimal("20.00"), 5),
                createSlab(6L, fy2425, newRegime, AgeCategory.GENERAL, new BigDecimal("1500000.01"), null, new BigDecimal("30.00"), 6)
        );

        // Old Regime Slabs (General <60)
        oldRegimeSlabs = Arrays.asList(
                createSlab(10L, fy2425, oldRegime, AgeCategory.GENERAL, new BigDecimal("0.00"), new BigDecimal("250000.00"), new BigDecimal("0.00"), 1),
                createSlab(11L, fy2425, oldRegime, AgeCategory.GENERAL, new BigDecimal("250000.01"), new BigDecimal("500000.00"), new BigDecimal("5.00"), 2),
                createSlab(12L, fy2425, oldRegime, AgeCategory.GENERAL, new BigDecimal("500000.01"), new BigDecimal("1000000.00"), new BigDecimal("20.00"), 3),
                createSlab(13L, fy2425, oldRegime, AgeCategory.GENERAL, new BigDecimal("1000000.01"), null, new BigDecimal("30.00"), 4)
        );

        // Old Regime Slabs (Senior 60-80)
        seniorOldRegimeSlabs = Arrays.asList(
                createSlab(20L, fy2425, oldRegime, AgeCategory.SENIOR, new BigDecimal("0.00"), new BigDecimal("300000.00"), new BigDecimal("0.00"), 1),
                createSlab(21L, fy2425, oldRegime, AgeCategory.SENIOR, new BigDecimal("300000.01"), new BigDecimal("500000.00"), new BigDecimal("5.00"), 2),
                createSlab(22L, fy2425, oldRegime, AgeCategory.SENIOR, new BigDecimal("500000.01"), new BigDecimal("1000000.00"), new BigDecimal("20.00"), 3),
                createSlab(23L, fy2425, oldRegime, AgeCategory.SENIOR, new BigDecimal("1000000.01"), null, new BigDecimal("30.00"), 4)
        );
    }

    private void mockNewRegimeRules() {
        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy2425));
        when(taxRegimeRepository.findByRegimeCode(RegimeType.NEW_REGIME)).thenReturn(Optional.of(newRegime));
        when(taxSlabRepository.findByFinancialYearAndTaxRegimeAndAgeCategoryAndIsActiveTrueOrderByDisplayOrderAsc(fy2425, newRegime, AgeCategory.GENERAL))
                .thenReturn(newRegimeSlabs);
        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, newRegime, "STANDARD_DEDUCTION_SALARY"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("75000.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, newRegime, "SEC_87A_INCOME_LIMIT"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("700000.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, newRegime, "SEC_87A_MAX_REBATE"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("25000.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndRuleKeyAndIsActiveTrue(fy2425, "CESS_RATE_PERCENTAGE"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("4.00")).build()));
    }

    @Test
    @DisplayName("Zero Gross Income: should produce zero taxable income and zero tax")
    void testZeroGrossIncome() {
        mockNewRegimeRules();

        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.NEW_REGIME)
                .grossSalary(BigDecimal.ZERO)
                .build();

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        assertThat(result.getGrossIncome()).isEqualByComparingTo("0.00");
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("0.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Low Income below Basic Exemption (e.g. ₹2.5 Lakhs): should produce zero tax")
    void testLowIncomeBelowBasicExemption() {
        mockNewRegimeRules();

        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.NEW_REGIME)
                .grossSalary(new BigDecimal("250000.00"))
                .build();

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("175000.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Boundary Value: Income exactly at ₹7.75L gives ₹7.00L net taxable -> ₹0 tax via 87A full rebate")
    void testBoundaryAt7Point75Lakhs() {
        mockNewRegimeRules();

        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.NEW_REGIME)
                .grossSalary(new BigDecimal("775000.00"))
                .build();

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("700000.00");
        assertThat(result.getRebate87A()).isEqualByComparingTo("20000.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Values Just Below Boundary: Income ₹7,74,999 (₹6,99,999 taxable) -> ₹0 tax via 87A rebate")
    void testJustBelowRebateBoundary() {
        mockNewRegimeRules();

        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.NEW_REGIME)
                .grossSalary(new BigDecimal("774999.00"))
                .build();

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("699999.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("0.00");
    }

    @Test
    @DisplayName("Values Just Above Boundary: ₹7,85,000 Gross (₹7,10,000 Net) -> Section 87A Marginal Relief applies")
    void testJustAboveBoundaryMarginalRelief() {
        mockNewRegimeRules();

        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.NEW_REGIME)
                .grossSalary(new BigDecimal("785000.00"))
                .build();

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        // Taxable Base = 7,10,000 (Exceeds 7,00,000 by 10,000)
        // Normal tax without relief = 20,000 + 1,000 = 21,000
        // Marginal relief caps tax to excess income over 7,00,000 = 10,000 (+ 4% cess = 10,400)
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("710000.00");
        assertThat(result.getTotalTaxPayable()).isLessThanOrEqualTo(new BigDecimal("10400.00"));
    }

    @Test
    @DisplayName("FY 24-25 New Regime: Income ₹12.75 Lakhs should yield ₹83,200 Total Tax (with 4% Cess)")
    void testNewRegime12Point75Lakhs() {
        mockNewRegimeRules();

        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.NEW_REGIME)
                .grossSalary(new BigDecimal("1275000.00"))
                .build();

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("1200000.00");
        assertThat(result.getGrossTaxBeforeRebate()).isEqualByComparingTo("80000.00");
        assertThat(result.getHealthAndEducationCess()).isEqualByComparingTo("3200.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("83200.00");
    }

    @Test
    @DisplayName("FY 24-25 Old Regime: Salaried with 80C, 80D, and Home Loan interest deductions")
    void testOldRegimeWithDeductions() {
        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.OLD_REGIME)
                .grossSalary(new BigDecimal("1050000.00"))
                .section80C(new BigDecimal("180000.00"))
                .section80D(new BigDecimal("25000.00"))
                .homeLoanInterest24B(new BigDecimal("175000.00"))
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy2425));
        when(taxRegimeRepository.findByRegimeCode(RegimeType.OLD_REGIME)).thenReturn(Optional.of(oldRegime));
        when(taxSlabRepository.findByFinancialYearAndTaxRegimeAndAgeCategoryAndIsActiveTrueOrderByDisplayOrderAsc(fy2425, oldRegime, AgeCategory.GENERAL))
                .thenReturn(oldRegimeSlabs);

        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, oldRegime, "STANDARD_DEDUCTION_SALARY"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("50000.00")).build()));

        when(deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy2425, oldRegime, "SEC_80C"))
                .thenReturn(Optional.of(DeductionRule.builder().maxLimit(new BigDecimal("150000.00")).build()));
        when(deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy2425, oldRegime, "SEC_80CCD_1B"))
                .thenReturn(Optional.of(DeductionRule.builder().maxLimit(new BigDecimal("50000.00")).build()));
        when(deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy2425, oldRegime, "SEC_80D_SELF"))
                .thenReturn(Optional.of(DeductionRule.builder().maxLimit(new BigDecimal("25000.00")).build()));
        when(deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy2425, oldRegime, "SEC_24B"))
                .thenReturn(Optional.of(DeductionRule.builder().maxLimit(new BigDecimal("200000.00")).build()));

        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, oldRegime, "SEC_87A_INCOME_LIMIT"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("500000.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, oldRegime, "SEC_87A_MAX_REBATE"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("12500.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndRuleKeyAndIsActiveTrue(fy2425, "CESS_RATE_PERCENTAGE"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("4.00")).build()));

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);

        assertThat(result).isNotNull();
        assertThat(result.getTotalDeductions()).isEqualByComparingTo("350000.00");
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("650000.00");
        assertThat(result.getGrossTaxBeforeRebate()).isEqualByComparingTo("42500.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("44200.00");
    }

    @Test
    @DisplayName("Section 10(13A) HRA Exemption Calculator Unit Test")
    void testHraExemptionCalculation() {
        BigDecimal exempt = hraCalculator.calculateExemption(
                new BigDecimal("600000.00"),
                new BigDecimal("240000.00"),
                new BigDecimal("200000.00"),
                true
        );
        assertThat(exempt).isEqualByComparingTo("140000.00");
    }

    @Test
    @DisplayName("Old Regime Senior Citizen (Age 60-80) starts taxing only above ₹3 Lakhs")
    void testOldRegimeSeniorCitizenSlabs() {
        CalculationInput input = CalculationInput.builder()
                .financialYear(FinancialYearEnum.FY_2024_25)
                .regime(TaxRegimeEnum.OLD_REGIME)
                .ageCategory(AgeCategory.SENIOR)
                .grossSalary(new BigDecimal("400000.00"))
                .build();

        when(financialYearRepository.findByYearCode("2024-25")).thenReturn(Optional.of(fy2425));
        when(taxRegimeRepository.findByRegimeCode(RegimeType.OLD_REGIME)).thenReturn(Optional.of(oldRegime));
        when(taxSlabRepository.findByFinancialYearAndTaxRegimeAndAgeCategoryAndIsActiveTrueOrderByDisplayOrderAsc(fy2425, oldRegime, AgeCategory.SENIOR))
                .thenReturn(seniorOldRegimeSlabs);

        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, oldRegime, "STANDARD_DEDUCTION_SALARY"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("50000.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, oldRegime, "SEC_87A_INCOME_LIMIT"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("500000.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy2425, oldRegime, "SEC_87A_MAX_REBATE"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("12500.00")).build()));
        when(taxRuleRepository.findByFinancialYearAndRuleKeyAndIsActiveTrue(fy2425, "CESS_RATE_PERCENTAGE"))
                .thenReturn(Optional.of(TaxRule.builder().ruleValue(new BigDecimal("4.00")).build()));

        EngineTaxResult result = taxCalculationEngine.calculateTax(input);
        assertThat(result.getNetTaxableIncome()).isEqualByComparingTo("350000.00");
        assertThat(result.getGrossTaxBeforeRebate()).isEqualByComparingTo("2500.00");
        assertThat(result.getRebate87A()).isEqualByComparingTo("2500.00");
        assertThat(result.getTotalTaxPayable()).isEqualByComparingTo("0.00");
    }

    private TaxSlab createSlab(Long id, FinancialYear fy, TaxRegime regime, AgeCategory age, BigDecimal from, BigDecimal to, BigDecimal rate, int order) {
        return TaxSlab.builder()
                .id(id)
                .financialYear(fy)
                .taxRegime(regime)
                .ageCategory(age)
                .fromAmount(from)
                .toAmount(to)
                .ratePercentage(rate)
                .displayOrder(order)
                .isActive(true)
                .build();
    }
}

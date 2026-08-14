package com.taxease.engine.model;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.FinancialYear;
import com.taxease.dto.enums.TaxRegime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

/**
 * Pure Domain Input Model for Tax Calculation Engine.
 * Completely independent of Spring Web or HTTP layers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculationInput {

    private FinancialYear financialYear;
    private TaxRegime regime;
    @Builder.Default
    private AgeCategory ageCategory = AgeCategory.GENERAL;

    // Income Heads
    @Builder.Default
    private BigDecimal grossSalary = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal basicSalary = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal hraReceived = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal rentPaid = BigDecimal.ZERO;
    @Builder.Default
    private boolean isMetroCity = false;

    @Builder.Default
    private BigDecimal incomeFromOtherSources = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal savingsInterestIncome = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal housePropertyIncomeLoss = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal shortTermCapitalGains = BigDecimal.ZERO;
    @Builder.Default
    private BigDecimal longTermCapitalGains = BigDecimal.ZERO;

    // Section 80 Deductions (Old Regime)
    @Builder.Default
    private BigDecimal section80C = BigDecimal.ZERO;     // EPF, PPF, ELSS, Life Insurance (Max 1.5L)
    @Builder.Default
    private BigDecimal section80CCD1B = BigDecimal.ZERO; // Additional NPS (Max 50K)
    @Builder.Default
    private BigDecimal section80D = BigDecimal.ZERO;     // Health Insurance (Self/Family)
    @Builder.Default
    private BigDecimal section80DParents = BigDecimal.ZERO; // Health Insurance (Parents)
    @Builder.Default
    private boolean isParentsSeniorCitizen = false;
    @Builder.Default
    private BigDecimal section80E = BigDecimal.ZERO;     // Education Loan Interest
    @Builder.Default
    private BigDecimal section80G = BigDecimal.ZERO;     // Donations
    @Builder.Default
    private BigDecimal section80TTA = BigDecimal.ZERO;   // Savings Interest (Max 10K / 50K 80TTB)
    @Builder.Default
    private BigDecimal homeLoanInterest24B = BigDecimal.ZERO; // Self-occupied property home loan interest (Max 2L)

    // Dynamic additional deductions
    @Builder.Default
    private Map<String, BigDecimal> otherDeductions = new HashMap<>();
}

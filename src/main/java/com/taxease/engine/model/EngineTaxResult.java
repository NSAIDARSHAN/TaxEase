package com.taxease.engine.model;

import com.taxease.dto.enums.FinancialYear;
import com.taxease.dto.enums.TaxRegime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Immutable and Deterministic Tax Result produced by Java Tax Engine.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EngineTaxResult {

    private TaxRegime regime;
    private FinancialYear financialYear;

    // Income Sums
    private BigDecimal grossIncome;
    private BigDecimal standardDeduction;
    private BigDecimal totalExemptions;
    private BigDecimal totalDeductions;
    private BigDecimal netTaxableIncome;

    // Tax Components
    private BigDecimal grossTaxBeforeRebate;
    private BigDecimal rebate87A;
    private BigDecimal taxAfterRebate;
    private BigDecimal surcharge;
    private BigDecimal marginalRelief;
    private BigDecimal healthAndEducationCess;
    private BigDecimal totalTaxPayable;
    private BigDecimal effectiveTaxRatePercentage;

    // Detailed Audit & Visual Breakdowns
    @Builder.Default
    private List<CalculationBreakdown> slabBreakdowns = new ArrayList<>();

    @Builder.Default
    private List<DeductionBreakdown> deductionBreakdowns = new ArrayList<>();

    @Builder.Default
    private List<String> calculationAuditNotes = new ArrayList<>();
}

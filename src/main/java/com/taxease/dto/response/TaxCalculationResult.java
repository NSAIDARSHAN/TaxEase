package com.taxease.dto.response;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.entity.enums.RegimeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Detailed, verifiable Tax Calculation Result payload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxCalculationResult {

    private Long calculationId;
    private String uuid;
    private String financialYear;
    private String assessmentYear;
    private RegimeType selectedRegime;
    private AgeCategory ageCategory;

    // Income Figures
    private BigDecimal totalIncome;
    private IncomeBreakdownDTO incomeBreakdown;

    // Deductions & Exemptions
    private BigDecimal standardDeduction;
    private BigDecimal totalExemptions;
    private BigDecimal totalDeductions;
    private BigDecimal allowedDeductions;
    @Builder.Default
    private List<DeductionItemDTO> deductionsBreakdown = new ArrayList<>();

    // Taxable Base
    private BigDecimal taxableIncome;

    // Slab Computation
    private BigDecimal taxBeforeApplicableComponents; // Gross slab tax before rebate/cess
    @Builder.Default
    private List<SlabCalculationItemDTO> slabWiseCalculation = new ArrayList<>();

    // Applicable Components
    private ApplicableTaxComponentsDTO applicableComponents;

    // Final Net Liability
    private BigDecimal finalEstimatedLiability;
    private BigDecimal effectiveTaxRate;

    private LocalDateTime calculationTimestamp;
    @Builder.Default
    private List<String> calculationAuditNotes = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class IncomeBreakdownDTO {
        private BigDecimal grossSalary;
        private BigDecimal basicSalary;
        private BigDecimal hraReceived;
        private BigDecimal rentPaid;
        private boolean isMetroCity;
        private BigDecimal incomeFromOtherSources;
        private BigDecimal savingsInterestIncome;
        private BigDecimal housePropertyIncomeLoss;
        private BigDecimal shortTermCapitalGains;
        private BigDecimal longTermCapitalGains;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class DeductionItemDTO {
        private String sectionCode;
        private String sectionName;
        private BigDecimal declaredAmount;
        private BigDecimal allowedAmount;
        private BigDecimal statutoryCap;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SlabCalculationItemDTO {
        private String slabRange;
        private BigDecimal ratePercentage;
        private BigDecimal taxableAmountInSlab;
        private BigDecimal taxInSlab;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ApplicableTaxComponentsDTO {
        private BigDecimal standardDeduction;
        private BigDecimal rebate87A;
        private BigDecimal marginalRelief87A;
        private BigDecimal surcharge;
        private BigDecimal surchargeMarginalRelief;
        private BigDecimal healthAndEducationCess;
    }
}

package com.taxease.dto.response;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.entity.enums.RegimeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Side-by-Side Tax Regime Comparison Result.
 * Delivers detailed calculations for both New Regime and Old Regime,
 * financial difference, mathematical recommendation, and legal disclaimer.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxComparisonResult {

    private String financialYear;
    private String assessmentYear;
    private AgeCategory ageCategory;
    private BigDecimal grossIncome;

    // Detailed Regime Calculation Results
    private TaxCalculationResult newRegime;
    private TaxCalculationResult oldRegime;

    // Comparison Metrics
    private BigDecimal differenceAmount;
    private RegimeType recommendedRegime;
    private boolean isEqual;
    private BigDecimal taxSavings;
    private String recommendationMessage;

    // Mandatory Disclaimer
    private String disclaimer;
    private LocalDateTime comparisonTimestamp;
}

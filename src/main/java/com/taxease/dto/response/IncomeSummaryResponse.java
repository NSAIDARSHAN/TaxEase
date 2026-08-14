package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated Income Summary for a specific Financial Year.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncomeSummaryResponse {

    private String financialYear;
    private String assessmentYear;

    private BigDecimal totalGrossIncome;
    private BigDecimal totalExemptIncome;
    private BigDecimal totalTaxableIncome;

    private long totalIncomeEntries;

    @Builder.Default
    private List<CategoryIncomeSummary> categorySummaries = new ArrayList<>();
}

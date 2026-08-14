package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated Deduction Summary for a Financial Year with statutory capping.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionSummaryResponse {

    private String financialYear;

    private BigDecimal totalDeclaredAmount;
    private BigDecimal totalEligibleAmount;
    private BigDecimal totalDisallowedAmount;

    private long totalDeductionEntries;

    @Builder.Default
    private List<CategoryDeductionSummary> sectionSummaries = new ArrayList<>();
}

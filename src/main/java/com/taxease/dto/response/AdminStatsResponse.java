package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Map;

/**
 * System-wide Statistics Response for Admin Dashboard.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminStatsResponse {

    private long totalUsers;
    private long activeUsers;
    private long totalTaxCalculations;
    private long totalDocumentsUploaded;
    private long totalAIInteractions;

    private BigDecimal averageGrossSalary;
    private BigDecimal averageTaxCalculated;

    private Map<String, Long> calculationsByRegime;
    private Map<String, Long> usersByEmploymentType;
}

package com.taxease.dto.response;

import com.taxease.entity.enums.RegimeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Summary DTO for historical tax calculation records.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxCalculationSummaryResponse {

    private Long id;
    private String uuid;
    private String financialYear;
    private String assessmentYear;
    private RegimeType regime;
    private BigDecimal grossIncome;
    private BigDecimal netTaxableIncome;
    private BigDecimal totalTaxPayable;
    private BigDecimal effectiveTaxRate;
    private LocalDateTime createdAt;
}

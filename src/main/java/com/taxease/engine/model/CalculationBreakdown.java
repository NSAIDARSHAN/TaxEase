package com.taxease.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Slab-by-Slab Calculation Item for Tax Audit Trail.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalculationBreakdown {

    private String slabRange;
    private BigDecimal slabRatePercentage;
    private BigDecimal taxableAmountInSlab;
    private BigDecimal taxCalculatedForSlab;
}

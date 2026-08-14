package com.taxease.engine.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Breakdown of itemized deduction section calculations.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionBreakdown {

    private String sectionCode;
    private String description;
    private BigDecimal declaredAmount;
    private BigDecimal eligibleAmount;
    private BigDecimal statutoryCap;
}

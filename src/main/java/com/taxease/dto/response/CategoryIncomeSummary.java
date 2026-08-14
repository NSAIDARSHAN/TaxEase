package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Head-wise Category Income Summary.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryIncomeSummary {

    private String categoryCode;
    private String categoryName;
    private BigDecimal grossAmount;
    private BigDecimal exemptAmount;
    private BigDecimal taxableAmount;
    private BigDecimal percentageOfTotal;
    private long entriesCount;
}

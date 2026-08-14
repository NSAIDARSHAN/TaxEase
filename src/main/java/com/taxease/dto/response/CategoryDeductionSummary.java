package com.taxease.dto.response;

import com.taxease.entity.enums.ApplicableRegime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Section-wise Deduction Summary with statutory cap analysis.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CategoryDeductionSummary {

    private String sectionCode;
    private String sectionName;
    private BigDecimal declaredAmount;
    private BigDecimal eligibleAmount;
    private BigDecimal disallowedAmount;
    private BigDecimal statutoryCap;
    private ApplicableRegime applicableRegime;
    private long entriesCount;
}

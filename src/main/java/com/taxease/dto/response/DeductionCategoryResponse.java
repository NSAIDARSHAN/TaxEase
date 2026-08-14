package com.taxease.dto.response;

import com.taxease.entity.enums.ApplicableRegime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Deduction Category Response DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionCategoryResponse {

    private Long id;
    private String sectionCode;
    private String sectionName;
    private String description;
    private BigDecimal maxLimit;
    private ApplicableRegime applicableRegime;
    private int displayOrder;
}

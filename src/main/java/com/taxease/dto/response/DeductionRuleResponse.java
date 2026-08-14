package com.taxease.dto.response;

import com.taxease.entity.enums.RegimeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionRuleResponse {

    private Long id;
    private String financialYear;
    private RegimeType regimeType;
    private Long deductionCategoryId;
    private String sectionCode;
    private String sectionName;
    private BigDecimal maxLimit;
    private boolean isAllowedInRegime;
    private String description;
    private int displayOrder;
    private boolean isActive;
}

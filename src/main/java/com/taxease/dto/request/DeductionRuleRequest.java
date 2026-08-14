package com.taxease.dto.request;

import com.taxease.entity.enums.RegimeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionRuleRequest {

    @NotBlank(message = "Financial year code is required")
    private String financialYear;

    private RegimeType regimeType;

    @NotNull(message = "Deduction category ID is required")
    private Long deductionCategoryId;

    @NotBlank(message = "Section code is required (e.g. SEC_80C)")
    private String sectionCode;

    private BigDecimal maxLimit;
    private boolean isAllowedInRegime;
    private String description;
    private int displayOrder;
    private boolean isActive;
}

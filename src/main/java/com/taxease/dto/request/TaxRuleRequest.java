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
public class TaxRuleRequest {

    @NotBlank(message = "Financial year code is required")
    private String financialYear;

    private RegimeType regimeType; // Nullable if universal rule

    @NotBlank(message = "Rule key is required (e.g. STANDARD_DEDUCTION_SALARY)")
    private String ruleKey;

    @NotNull(message = "Rule value is required")
    private BigDecimal ruleValue;

    private String description;
    private boolean isActive;
}

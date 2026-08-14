package com.taxease.dto.request;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.entity.enums.RegimeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxSlabRequest {

    @NotBlank(message = "Financial year code is required")
    private String financialYear;

    @NotNull(message = "Regime type is required (NEW_REGIME or OLD_REGIME)")
    private RegimeType regimeType;

    @Builder.Default
    private AgeCategory ageCategory = AgeCategory.GENERAL;

    @NotNull(message = "From amount is required")
    @PositiveOrZero(message = "From amount must be zero or positive")
    private BigDecimal fromAmount;

    private BigDecimal toAmount; // Null for highest slab (e.g. above 15 Lakhs)

    @NotNull(message = "Rate percentage is required")
    @PositiveOrZero(message = "Rate percentage must be zero or positive")
    private BigDecimal ratePercentage;

    private int displayOrder;
    private boolean isActive;
}

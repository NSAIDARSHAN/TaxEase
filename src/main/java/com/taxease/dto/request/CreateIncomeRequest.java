package com.taxease.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for creating a new income entry.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateIncomeRequest {

    @NotBlank(message = "Financial year is required (e.g., 2024-25)")
    private String financialYear;

    @NotNull(message = "Income category ID is required")
    private Long categoryId;

    @NotBlank(message = "Source name or employer is required")
    @Size(min = 2, max = 150, message = "Source name must be between 2 and 150 characters")
    private String sourceName;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    private LocalDate incomeDate;

    @NotNull(message = "Gross amount is required")
    @PositiveOrZero(message = "Gross amount must be zero or positive")
    private BigDecimal grossAmount;

    @Builder.Default
    @PositiveOrZero(message = "Exempt amount must be zero or positive")
    private BigDecimal exemptAmount = BigDecimal.ZERO;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

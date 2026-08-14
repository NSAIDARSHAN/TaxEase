package com.taxease.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for creating a new deduction/investment claim.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateDeductionRequest {

    @NotBlank(message = "Financial year is required (e.g., 2024-25)")
    private String financialYear;

    @NotNull(message = "Deduction category ID is required")
    private Long categoryId;

    @NotBlank(message = "Investment or policy name is required")
    @Size(min = 2, max = 150, message = "Investment name must be between 2 and 150 characters")
    private String investmentName;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    private LocalDate investmentDate;

    @NotNull(message = "Declared amount is required")
    @Positive(message = "Declared amount must be greater than zero")
    private BigDecimal declaredAmount;

    private Long proofDocumentId;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

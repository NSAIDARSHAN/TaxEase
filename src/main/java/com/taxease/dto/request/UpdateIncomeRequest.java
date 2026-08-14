package com.taxease.dto.request;

import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for updating an existing income entry.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateIncomeRequest {

    private Long categoryId;

    @Size(min = 2, max = 150, message = "Source name must be between 2 and 150 characters")
    private String sourceName;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    private LocalDate incomeDate;

    @PositiveOrZero(message = "Gross amount must be zero or positive")
    private BigDecimal grossAmount;

    @PositiveOrZero(message = "Exempt amount must be zero or positive")
    private BigDecimal exemptAmount;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

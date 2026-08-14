package com.taxease.dto.request;

import com.taxease.entity.enums.DeductionStatus;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Request payload for updating an existing deduction entry.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateDeductionRequest {

    private Long categoryId;

    @Size(min = 2, max = 150, message = "Investment name must be between 2 and 150 characters")
    private String investmentName;

    @Size(max = 255, message = "Description must not exceed 255 characters")
    private String description;

    private LocalDate investmentDate;

    @Positive(message = "Declared amount must be greater than zero")
    private BigDecimal declaredAmount;

    private Long proofDocumentId;

    private DeductionStatus status;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

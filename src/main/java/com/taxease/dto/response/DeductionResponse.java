package com.taxease.dto.response;

import com.taxease.entity.enums.ApplicableRegime;
import com.taxease.entity.enums.DeductionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Deduction Item Response payload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeductionResponse {

    private Long id;
    private Long userId;
    private String financialYear;

    // Category Details
    private Long categoryId;
    private String sectionCode;
    private String sectionName;
    private BigDecimal statutoryCap;
    private ApplicableRegime applicableRegime;

    private String investmentName;
    private String description;
    private LocalDate investmentDate;

    private BigDecimal declaredAmount;
    private BigDecimal verifiedAmount;
    private BigDecimal eligibleAmount;
    private DeductionStatus status;

    private Long proofDocumentId;
    private String proofDocumentName;

    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

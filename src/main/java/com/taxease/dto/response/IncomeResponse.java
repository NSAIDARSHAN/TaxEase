package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Income Item Response payload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncomeResponse {

    private Long id;
    private Long userId;
    private String financialYear;

    // Category Details
    private Long categoryId;
    private String categoryCode;
    private String categoryName;

    private String sourceName;
    private String description;
    private LocalDate incomeDate;

    private BigDecimal grossAmount;
    private BigDecimal exemptAmount;
    private BigDecimal taxableAmount;

    private String notes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

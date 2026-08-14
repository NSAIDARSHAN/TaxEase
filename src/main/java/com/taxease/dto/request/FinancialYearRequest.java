package com.taxease.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancialYearRequest {

    @NotBlank(message = "Financial year code is required (e.g. 2026-27)")
    private String yearCode;

    @NotBlank(message = "Assessment year is required (e.g. 2027-28)")
    private String assessmentYear;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    private LocalDate endDate;

    private boolean isCurrent;
    private boolean isFilingActive;
}

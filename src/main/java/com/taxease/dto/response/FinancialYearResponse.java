package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancialYearResponse {

    private Long id;
    private String yearCode;
    private String assessmentYear;
    private LocalDate startDate;
    private LocalDate endDate;
    private boolean isCurrent;
    private boolean isFilingActive;
}

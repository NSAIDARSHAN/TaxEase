package com.taxease.dto.enums;

/**
 * Supported Financial Years and corresponding Assessment Years.
 */
public enum FinancialYear {
    FY_2023_24("2023-24", "2024-25"),
    FY_2024_25("2024-25", "2025-26"),
    FY_2025_26("2025-26", "2026-27");

    private final String financialYear;
    private final String assessmentYear;

    FinancialYear(String financialYear, String assessmentYear) {
        this.financialYear = financialYear;
        this.assessmentYear = assessmentYear;
    }

    public String getFinancialYear() {
        return financialYear;
    }

    public String getAssessmentYear() {
        return assessmentYear;
    }

    public static FinancialYear fromString(String fy) {
        for (FinancialYear year : values()) {
            if (year.financialYear.equalsIgnoreCase(fy) || year.name().equalsIgnoreCase(fy)) {
                return year;
            }
        }
        throw new IllegalArgumentException("Unsupported Financial Year: " + fy);
    }
}

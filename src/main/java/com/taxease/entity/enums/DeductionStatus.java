package com.taxease.entity.enums;

/**
 * Verification status for claimed tax deductions.
 */
public enum DeductionStatus {
    DECLARED("Declared by taxpayer"),
    VERIFIED("Verified with document proof"),
    REJECTED("Rejected due to invalid or missing proof"),
    AUTO_CALCULATED("Calculated automatically from tax rules");

    private final String description;

    DeductionStatus(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

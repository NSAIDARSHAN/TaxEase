package com.taxease.entity.enums;

/**
 * Income Tax Regime Classification.
 */
public enum RegimeType {
    OLD_REGIME("Old Tax Regime with deductions & exemptions"),
    NEW_REGIME("New Tax Regime under Section 115BAC");

    private final String description;

    RegimeType(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

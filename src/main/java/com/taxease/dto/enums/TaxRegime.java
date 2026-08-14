package com.taxease.dto.enums;

/**
 * Supported Income Tax Regimes in India.
 */
public enum TaxRegime {
    OLD_REGIME("Old Tax Regime with standard deductions & exemptions"),
    NEW_REGIME("New Tax Regime under Section 115BAC with reduced slab rates");

    private final String description;

    TaxRegime(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

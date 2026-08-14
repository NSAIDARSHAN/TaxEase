package com.taxease.entity.enums;

/**
 * Tax Regime Applicability for Deductions and Exemptions.
 */
public enum ApplicableRegime {
    OLD_ONLY("Applicable only under Old Tax Regime"),
    NEW_ONLY("Applicable only under New Tax Regime"),
    BOTH("Applicable under both Old and New Tax Regimes");

    private final String description;

    ApplicableRegime(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

package com.taxease.entity.enums;

/**
 * Indian Income Tax Residential Status.
 */
public enum ResidentialStatus {
    RESIDENT_INDIVIDUAL("Resident Individual"),
    NON_RESIDENT_INDIAN("Non-Resident Indian (NRI)"),
    RESIDENT_NOT_ORDINARILY_RESIDENT("Resident but Not Ordinarily Resident (RNOR)");

    private final String displayName;

    ResidentialStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}

package com.taxease.dto.enums;

/**
 * Taxpayer Age Categories for slab qualification.
 */
public enum AgeCategory {
    GENERAL("Below 60 Years"),
    SENIOR("Senior Citizen (60 to 80 Years)"),
    SUPER_SENIOR("Super Senior Citizen (Above 80 Years)");

    private final String label;

    AgeCategory(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

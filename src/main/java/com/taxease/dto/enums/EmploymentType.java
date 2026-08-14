package com.taxease.dto.enums;

/**
 * Taxpayer Employment Classification.
 */
public enum EmploymentType {
    SALARIED("Salaried Employee"),
    BUSINESS_PROFESSIONAL("Business / Self-Employed Professional"),
    PENSIONER("Pensioner"),
    OTHER("Other Income Earner");

    private final String title;

    EmploymentType(String title) {
        this.title = title;
    }

    public String getTitle() {
        return title;
    }
}

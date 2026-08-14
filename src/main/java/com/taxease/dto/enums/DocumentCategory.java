package com.taxease.dto.enums;

/**
 * Supported Tax Document Categories.
 */
public enum DocumentCategory {
    FORM_16("Form 16 / TDS Certificate from Employer"),
    FORM_26AS("Form 26AS Tax Credit Statement"),
    AIS_TIS("Annual Information Statement (AIS) / Taxpayer Information Summary"),
    INVESTMENT_PROOF_80C("Section 80C Investment Proofs (ELSS, PPF, Insurance, EPF)"),
    HEALTH_INSURANCE_80D("Section 80D Mediclaim Premium Receipts"),
    RENT_RECEIPT_HRA("House Rent Receipts / Landlord PAN Declaration"),
    HOME_LOAN_INTEREST_24B("Home Loan Interest & Principal Repayment Certificate"),
    SALARY_SLIP("Monthly Salary Slip"),
    ITR_ACKNOWLEDGEMENT("ITR-V Acknowledgement Copy");

    private final String description;

    DocumentCategory(String description) {
        this.description = description;
    }

    public String getDescription() {
        return description;
    }
}

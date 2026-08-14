package com.taxease.entity.enums;

/**
 * Tax Computation Component Classification.
 */
public enum TaxComponentType {
    INCOME("Gross / Head-wise Income"),
    EXEMPTION("Section 10 Exemptions (HRA, LTA, etc.)"),
    STANDARD_DEDUCTION("Standard Deduction under Sec 16(ia) / 115BAC"),
    DEDUCTION("Chapter VI-A Deductions (80C, 80D, 80CCD, 80G, etc.)"),
    NET_TAXABLE_INCOME("Net Taxable Income"),
    TAX_SLAB("Progressive Slab Tax"),
    REBATE("Section 87A Tax Rebate"),
    SURCHARGE("High Income Surcharge"),
    MARGINAL_RELIEF("Marginal Relief Adjustment"),
    CESS("4% Health and Education Cess"),
    TOTAL_TAX_PAYABLE("Final Net Tax Payable");

    private final String label;

    TaxComponentType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}

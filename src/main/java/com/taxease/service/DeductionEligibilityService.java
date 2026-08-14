package com.taxease.service;

import com.taxease.entity.Deduction;
import com.taxease.entity.FinancialYear;

import java.math.BigDecimal;
import java.util.List;

/**
 * Service for calculating statutory deduction eligibility based on financial-year tax rules and limits.
 * Ensures declarations exceeding statutory thresholds are capped appropriately.
 */
public interface DeductionEligibilityService {

    /**
     * Calculates the statutory eligible amount for a single deduction entry considering its category and FY rules.
     *
     * @param categoryCode The section code (e.g. SEC_80C, SEC_80CCD_1B)
     * @param declaredAmount The amount declared by the taxpayer
     * @param fy Financial Year entity
     * @param existingEligibleSum Sum of already declared eligible amounts under the same section
     * @return Eligible amount capped by remaining statutory allowance
     */
    BigDecimal calculateEligibleAmount(String categoryCode, BigDecimal declaredAmount, FinancialYear fy, BigDecimal existingEligibleSum);

    /**
     * Recalculates and updates eligibility for a collection of deductions under a financial year.
     *
     * @param deductions List of user deduction entries
     * @param fy Financial Year entity
     * @return Updated list with adjusted eligible amounts
     */
    List<Deduction> recalculateAllEligibilities(List<Deduction> deductions, FinancialYear fy);
}

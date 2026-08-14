package com.taxease.engine.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculator for Section 10(13A) House Rent Allowance (HRA) Exemption.
 * Deterministically applies the statutory 3-rule minimum formula:
 * 1. Actual HRA received from employer
 * 2. Rent paid minus 10% of Basic Salary (if positive)
 * 3. 50% of Basic Salary (for Metro cities: Delhi, Mumbai, Kolkata, Chennai) or 40% (Non-Metro)
 */
@Component
public class HraExemptionCalculator {

    public BigDecimal calculateExemption(BigDecimal basicSalary, BigDecimal hraReceived, BigDecimal rentPaid, boolean isMetroCity) {
        if (basicSalary == null || basicSalary.compareTo(BigDecimal.ZERO) <= 0 ||
                hraReceived == null || hraReceived.compareTo(BigDecimal.ZERO) <= 0 ||
                rentPaid == null || rentPaid.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        // Rule 1: Actual HRA received
        BigDecimal rule1 = hraReceived;

        // Rule 2: Rent Paid - 10% of Basic Salary
        BigDecimal tenPercentBasic = basicSalary.multiply(new BigDecimal("0.10"));
        BigDecimal rule2 = rentPaid.subtract(tenPercentBasic).max(BigDecimal.ZERO);

        // Rule 3: 50% of Basic (Metro) or 40% (Non-Metro)
        BigDecimal metroFactor = isMetroCity ? new BigDecimal("0.50") : new BigDecimal("0.40");
        BigDecimal rule3 = basicSalary.multiply(metroFactor);

        // Result is the statutory minimum of the three rules
        BigDecimal exemptHra = rule1.min(rule2).min(rule3);

        return exemptHra.setScale(2, RoundingMode.HALF_UP);
    }
}

package com.taxease.engine.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculator for Section 87A Tax Rebate and Marginal Relief.
 * Handles Old Regime full rebate (threshold e.g. ₹5,00,000) and
 * New Regime full rebate (threshold e.g. ₹7,00,000) with marginal relief for incomes slightly exceeding threshold.
 */
@Component
public class Rebate87ACalculator {

    public RebateResult calculateRebate(BigDecimal netTaxableIncome, BigDecimal grossTax,
                                        BigDecimal thresholdIncome, BigDecimal maxRebateAmount,
                                        boolean isNewRegime) {
        if (netTaxableIncome == null || grossTax == null || grossTax.compareTo(BigDecimal.ZERO) <= 0 ||
                thresholdIncome == null || maxRebateAmount == null) {
            return new RebateResult(BigDecimal.ZERO, BigDecimal.ZERO);
        }

        // Case 1: Taxable income is within the rebate threshold (Full rebate)
        if (netTaxableIncome.compareTo(thresholdIncome) <= 0) {
            BigDecimal rebate = grossTax.min(maxRebateAmount);
            return new RebateResult(rebate.setScale(2, RoundingMode.HALF_UP), BigDecimal.ZERO);
        }

        // Case 2: Section 87A Marginal Relief under New Regime (Section 115BAC proviso)
        // If taxable income slightly exceeds threshold, tax payable cannot exceed excess income over threshold
        if (isNewRegime) {
            BigDecimal excessIncome = netTaxableIncome.subtract(thresholdIncome);
            if (grossTax.compareTo(excessIncome) > 0) {
                BigDecimal marginalRelief = grossTax.subtract(excessIncome);
                return new RebateResult(BigDecimal.ZERO, marginalRelief.setScale(2, RoundingMode.HALF_UP));
            }
        }

        return new RebateResult(BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public record RebateResult(BigDecimal rebate87A, BigDecimal marginalRelief87A) {}
}

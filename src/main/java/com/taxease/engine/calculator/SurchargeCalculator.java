package com.taxease.engine.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculator for High-Income Surcharges and Surcharge Marginal Relief.
 */
@Component
public class SurchargeCalculator {

    private static final BigDecimal FIFTY_LAKHS = new BigDecimal("5000000.00");
    private static final BigDecimal ONE_CRORE = new BigDecimal("10000000.00");
    private static final BigDecimal TWO_CRORES = new BigDecimal("20000000.00");
    private static final BigDecimal FIVE_CRORES = new BigDecimal("50000000.00");

    public SurchargeResult calculateSurcharge(BigDecimal netTaxableIncome, BigDecimal baseTax, boolean isNewRegime) {
        if (netTaxableIncome == null || baseTax == null || netTaxableIncome.compareTo(FIFTY_LAKHS) <= 0) {
            return new SurchargeResult(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        }

        BigDecimal rate;
        BigDecimal threshold;

        if (netTaxableIncome.compareTo(FIVE_CRORES) > 0) {
            rate = isNewRegime ? new BigDecimal("0.25") : new BigDecimal("0.37");
            threshold = FIVE_CRORES;
        } else if (netTaxableIncome.compareTo(TWO_CRORES) > 0) {
            rate = new BigDecimal("0.25");
            threshold = TWO_CRORES;
        } else if (netTaxableIncome.compareTo(ONE_CRORE) > 0) {
            rate = new BigDecimal("0.15");
            threshold = ONE_CRORE;
        } else {
            rate = new BigDecimal("0.10");
            threshold = FIFTY_LAKHS;
        }

        BigDecimal rawSurcharge = baseTax.multiply(rate).setScale(2, RoundingMode.HALF_UP);

        // Marginal Relief on Surcharge Check
        // Total Tax + Surcharge on Income should not exceed (Tax on Threshold + Excess Income over Threshold)
        BigDecimal excessIncome = netTaxableIncome.subtract(threshold);
        // Estimate tax at threshold level (conservative proportional approximation)
        BigDecimal taxAtThreshold = baseTax.multiply(threshold).divide(netTaxableIncome, 2, RoundingMode.HALF_UP);
        BigDecimal maxAllowableTaxAndSurcharge = taxAtThreshold.add(excessIncome);
        BigDecimal currentTaxAndSurcharge = baseTax.add(rawSurcharge);

        BigDecimal marginalRelief = BigDecimal.ZERO;
        if (currentTaxAndSurcharge.compareTo(maxAllowableTaxAndSurcharge) > 0) {
            marginalRelief = currentTaxAndSurcharge.subtract(maxAllowableTaxAndSurcharge).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal netSurcharge = rawSurcharge.subtract(marginalRelief).max(BigDecimal.ZERO);

        return new SurchargeResult(rate.multiply(new BigDecimal("100")), netSurcharge, marginalRelief);
    }

    public record SurchargeResult(BigDecimal surchargeRatePercentage, BigDecimal netSurcharge, BigDecimal marginalRelief) {}
}

package com.taxease.engine.calculator;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calculator for Health and Education Cess.
 * Mandatory statutory levy calculated on (Tax + Surcharge - Rebate).
 */
@Component
public class CessCalculator {

    public BigDecimal calculateCess(BigDecimal taxableBaseAmount, BigDecimal cessRatePercentage) {
        if (taxableBaseAmount == null || taxableBaseAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal rate = (cessRatePercentage != null) ? cessRatePercentage : new BigDecimal("4.00");
        return taxableBaseAmount.multiply(rate)
                .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
    }
}

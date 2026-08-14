package com.taxease.engine.strategy;

import com.taxease.engine.model.CalculationInput;
import com.taxease.engine.model.EngineTaxResult;

/**
 * Strategy interface for tax calculation execution.
 */
public interface TaxCalculationStrategy {

    EngineTaxResult execute(CalculationInput input);
}

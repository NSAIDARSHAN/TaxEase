package com.taxease.engine.strategy;

import com.taxease.engine.TaxCalculationEngine;
import com.taxease.engine.model.CalculationInput;
import com.taxease.engine.model.EngineTaxResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Universal, fully configurable tax strategy delegating directly to the data-driven TaxCalculationEngine.
 */
@Component
@RequiredArgsConstructor
public class ConfigurableTaxStrategy implements TaxCalculationStrategy {

    private final TaxCalculationEngine taxCalculationEngine;

    @Override
    public EngineTaxResult execute(CalculationInput input) {
        return taxCalculationEngine.calculateTax(input);
    }
}

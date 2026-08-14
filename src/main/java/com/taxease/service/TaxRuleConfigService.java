package com.taxease.service;

import com.taxease.dto.request.*;
import com.taxease.dto.response.*;
import com.taxease.entity.enums.RegimeType;

import java.util.List;

/**
 * Service for Managing Versioned Tax Rules, Slabs, Financial Years, and Regimes.
 */
public interface TaxRuleConfigService {

    // Financial Years
    FinancialYearResponse createFinancialYear(FinancialYearRequest request);
    FinancialYearResponse updateFinancialYear(Long id, FinancialYearRequest request);
    List<FinancialYearResponse> getAllFinancialYears();
    List<FinancialYearResponse> getActiveFinancialYears();

    // Tax Regimes
    List<TaxRegimeResponse> getAllTaxRegimes();

    // Tax Slabs
    TaxSlabResponse createTaxSlab(TaxSlabRequest request);
    TaxSlabResponse updateTaxSlab(Long id, TaxSlabRequest request);
    void deleteTaxSlab(Long id);
    List<TaxSlabResponse> getTaxSlabs(String financialYear, RegimeType regimeType);

    // Tax Rules
    TaxRuleResponse createTaxRule(TaxRuleRequest request);
    TaxRuleResponse updateTaxRule(Long id, TaxRuleRequest request);
    void deleteTaxRule(Long id);
    List<TaxRuleResponse> getTaxRules(String financialYear, RegimeType regimeType);

    // Deduction Rules
    DeductionRuleResponse createDeductionRule(DeductionRuleRequest request);
    DeductionRuleResponse updateDeductionRule(Long id, DeductionRuleRequest request);
    void deleteDeductionRule(Long id);
    List<DeductionRuleResponse> getDeductionRules(String financialYear, RegimeType regimeType);
}

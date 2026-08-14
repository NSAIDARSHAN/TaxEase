package com.taxease.service;

import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.dto.response.TaxCalculationSummaryResponse;
import com.taxease.security.UserPrincipal;

import java.util.List;

/**
 * Service Interface for Deterministic Tax Calculation and Assessment Persistence.
 */
public interface TaxCalculationService {

    TaxCalculationResult calculateAndSaveTax(TaxCalculationRequest request, UserPrincipal principal);

    TaxCalculationResult getCalculationById(Long id, UserPrincipal principal);

    TaxCalculationResult getCalculationByUuid(String uuid, UserPrincipal principal);

    List<TaxCalculationSummaryResponse> getUserCalculationHistory(String financialYear, UserPrincipal principal);

    void deleteCalculation(Long id, UserPrincipal principal);
}

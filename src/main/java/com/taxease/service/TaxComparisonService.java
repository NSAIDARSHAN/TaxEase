package com.taxease.service;

import com.taxease.dto.request.TaxCompareRequest;
import com.taxease.dto.response.TaxComparisonResult;
import com.taxease.security.UserPrincipal;

/**
 * Service Interface for Side-by-Side Tax Regime Comparison.
 */
public interface TaxComparisonService {

    TaxComparisonResult compareRegimes(TaxCompareRequest request, UserPrincipal principal);
}

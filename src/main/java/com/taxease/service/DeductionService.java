package com.taxease.service;

import com.taxease.dto.request.CreateDeductionRequest;
import com.taxease.dto.request.UpdateDeductionRequest;
import com.taxease.dto.response.DeductionCategoryResponse;
import com.taxease.dto.response.DeductionResponse;
import com.taxease.dto.response.DeductionSummaryResponse;
import com.taxease.entity.enums.DeductionStatus;
import com.taxease.security.UserPrincipal;

import java.util.List;

/**
 * Service Interface for User Deduction and Investment Claim Management.
 */
public interface DeductionService {

    DeductionResponse createDeduction(CreateDeductionRequest request, UserPrincipal principal);

    DeductionResponse getDeductionById(Long id, UserPrincipal principal);

    DeductionResponse updateDeduction(Long id, UpdateDeductionRequest request, UserPrincipal principal);

    void deleteDeduction(Long id, UserPrincipal principal);

    List<DeductionResponse> getUserDeductions(String financialYear, Long categoryId, DeductionStatus status, String search, String sortBy, String direction, UserPrincipal principal);

    DeductionSummaryResponse getDeductionSummary(String financialYear, UserPrincipal principal);

    List<DeductionCategoryResponse> getAllDeductionCategories();
}

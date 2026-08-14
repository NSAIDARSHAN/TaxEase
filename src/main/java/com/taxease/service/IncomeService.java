package com.taxease.service;

import com.taxease.dto.request.CreateIncomeRequest;
import com.taxease.dto.request.UpdateIncomeRequest;
import com.taxease.dto.response.IncomeCategoryResponse;
import com.taxease.dto.response.IncomeResponse;
import com.taxease.dto.response.IncomeSummaryResponse;
import com.taxease.security.UserPrincipal;

import java.util.List;

/**
 * Service Interface for User Income Management.
 */
public interface IncomeService {

    IncomeResponse createIncome(CreateIncomeRequest request, UserPrincipal principal);

    IncomeResponse getIncomeById(Long id, UserPrincipal principal);

    IncomeResponse updateIncome(Long id, UpdateIncomeRequest request, UserPrincipal principal);

    void deleteIncome(Long id, UserPrincipal principal);

    List<IncomeResponse> getUserIncomes(String financialYear, Long categoryId, String search, String sortBy, String direction, UserPrincipal principal);

    IncomeSummaryResponse getIncomeSummary(String financialYear, UserPrincipal principal);

    List<IncomeCategoryResponse> getAllIncomeCategories();
}

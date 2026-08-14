package com.taxease.controller;

import com.taxease.dto.request.CreateIncomeRequest;
import com.taxease.dto.request.UpdateIncomeRequest;
import com.taxease.dto.response.ApiResponse;
import com.taxease.dto.response.IncomeCategoryResponse;
import com.taxease.dto.response.IncomeResponse;
import com.taxease.dto.response.IncomeSummaryResponse;
import com.taxease.security.UserPrincipal;
import com.taxease.service.IncomeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Income Management.
 */
@RestController
@RequestMapping("/api/v1/incomes")
@RequiredArgsConstructor
public class IncomeController {

    private final IncomeService incomeService;

    @PostMapping
    public ResponseEntity<ApiResponse<IncomeResponse>> createIncome(
            @Valid @RequestBody CreateIncomeRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        IncomeResponse response = incomeService.createIncome(request, principal);
        return new ResponseEntity<>(ApiResponse.success(response, "Income recorded successfully"), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IncomeResponse>> getIncomeById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        IncomeResponse response = incomeService.getIncomeById(id, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "Income retrieved successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<IncomeResponse>> updateIncome(
            @PathVariable Long id,
            @Valid @RequestBody UpdateIncomeRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        IncomeResponse response = incomeService.updateIncome(id, request, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "Income updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteIncome(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        incomeService.deleteIncome(id, principal);
        return ResponseEntity.ok(ApiResponse.success(null, "Income record deleted successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<IncomeResponse>>> getUserIncomes(
            @RequestParam(required = false) String financialYear,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<IncomeResponse> incomes = incomeService.getUserIncomes(financialYear, categoryId, search, sortBy, direction, principal);
        return ResponseEntity.ok(ApiResponse.success(incomes, "Incomes retrieved successfully"));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<IncomeSummaryResponse>> getIncomeSummary(
            @RequestParam(defaultValue = "2024-25") String financialYear,
            @AuthenticationPrincipal UserPrincipal principal) {
        IncomeSummaryResponse summary = incomeService.getIncomeSummary(financialYear, principal);
        return ResponseEntity.ok(ApiResponse.success(summary, "Income summary calculated successfully"));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<IncomeCategoryResponse>>> getIncomeCategories() {
        List<IncomeCategoryResponse> categories = incomeService.getAllIncomeCategories();
        return ResponseEntity.ok(ApiResponse.success(categories, "Income categories retrieved successfully"));
    }
}

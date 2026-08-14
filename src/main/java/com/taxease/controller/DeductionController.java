package com.taxease.controller;

import com.taxease.dto.request.CreateDeductionRequest;
import com.taxease.dto.request.UpdateDeductionRequest;
import com.taxease.dto.response.ApiResponse;
import com.taxease.dto.response.DeductionCategoryResponse;
import com.taxease.dto.response.DeductionResponse;
import com.taxease.dto.response.DeductionSummaryResponse;
import com.taxease.entity.enums.DeductionStatus;
import com.taxease.security.UserPrincipal;
import com.taxease.service.DeductionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Deduction and Investment Claim Management.
 */
@RestController
@RequestMapping("/api/v1/deductions")
@RequiredArgsConstructor
public class DeductionController {

    private final DeductionService deductionService;

    @PostMapping
    public ResponseEntity<ApiResponse<DeductionResponse>> createDeduction(
            @Valid @RequestBody CreateDeductionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DeductionResponse response = deductionService.createDeduction(request, principal);
        return new ResponseEntity<>(ApiResponse.success(response, "Deduction claim recorded successfully"), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DeductionResponse>> getDeductionById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        DeductionResponse response = deductionService.getDeductionById(id, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "Deduction retrieved successfully"));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<DeductionResponse>> updateDeduction(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDeductionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DeductionResponse response = deductionService.updateDeduction(id, request, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "Deduction updated successfully"));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDeduction(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        deductionService.deleteDeduction(id, principal);
        return ResponseEntity.ok(ApiResponse.success(null, "Deduction record deleted successfully"));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DeductionResponse>>> getUserDeductions(
            @RequestParam(required = false) String financialYear,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) DeductionStatus status,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "DESC") String direction,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<DeductionResponse> deductions = deductionService.getUserDeductions(financialYear, categoryId, status, search, sortBy, direction, principal);
        return ResponseEntity.ok(ApiResponse.success(deductions, "Deductions retrieved successfully"));
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<DeductionSummaryResponse>> getDeductionSummary(
            @RequestParam(defaultValue = "2024-25") String financialYear,
            @AuthenticationPrincipal UserPrincipal principal) {
        DeductionSummaryResponse summary = deductionService.getDeductionSummary(financialYear, principal);
        return ResponseEntity.ok(ApiResponse.success(summary, "Deduction summary calculated successfully"));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<DeductionCategoryResponse>>> getDeductionCategories() {
        List<DeductionCategoryResponse> categories = deductionService.getAllDeductionCategories();
        return ResponseEntity.ok(ApiResponse.success(categories, "Deduction categories retrieved successfully"));
    }
}

package com.taxease.controller;

import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.request.TaxCompareRequest;
import com.taxease.dto.response.ApiResponse;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.dto.response.TaxCalculationSummaryResponse;
import com.taxease.dto.response.TaxComparisonResult;
import com.taxease.security.UserPrincipal;
import com.taxease.service.TaxCalculationService;
import com.taxease.service.TaxComparisonService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Tax Calculation, Regime Comparison, and Assessment History.
 */
@RestController
@RequiredArgsConstructor
public class TaxCalculationController {

    private final TaxCalculationService calculationService;
    private final TaxComparisonService comparisonService;

    @PostMapping({"/api/tax/calculate", "/api/v1/tax/calculate"})
    public ResponseEntity<ApiResponse<TaxCalculationResult>> calculateTax(
            @Valid @RequestBody TaxCalculationRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaxCalculationResult result = calculationService.calculateAndSaveTax(request, principal);
        return new ResponseEntity<>(ApiResponse.success(result, "Tax calculation completed successfully"), HttpStatus.OK);
    }

    @PostMapping({"/api/tax/compare", "/api/v1/tax/compare"})
    public ResponseEntity<ApiResponse<TaxComparisonResult>> compareRegimes(
            @Valid @RequestBody TaxCompareRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaxComparisonResult result = comparisonService.compareRegimes(request, principal);
        return new ResponseEntity<>(ApiResponse.success(result, "Tax regime comparison completed successfully"), HttpStatus.OK);
    }

    @GetMapping({"/api/tax/calculations/{id}", "/api/v1/tax/calculations/{id}"})
    public ResponseEntity<ApiResponse<TaxCalculationResult>> getCalculationById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaxCalculationResult result = calculationService.getCalculationById(id, principal);
        return ResponseEntity.ok(ApiResponse.success(result, "Tax calculation retrieved successfully"));
    }

    @GetMapping({"/api/tax/calculations/ref/{uuid}", "/api/v1/tax/calculations/ref/{uuid}"})
    public ResponseEntity<ApiResponse<TaxCalculationResult>> getCalculationByUuid(
            @PathVariable String uuid,
            @AuthenticationPrincipal UserPrincipal principal) {
        TaxCalculationResult result = calculationService.getCalculationByUuid(uuid, principal);
        return ResponseEntity.ok(ApiResponse.success(result, "Tax calculation retrieved successfully"));
    }

    @GetMapping({"/api/tax/history", "/api/v1/tax/history"})
    public ResponseEntity<ApiResponse<List<TaxCalculationSummaryResponse>>> getUserCalculationHistory(
            @RequestParam(required = false) String financialYear,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<TaxCalculationSummaryResponse> history = calculationService.getUserCalculationHistory(financialYear, principal);
        return ResponseEntity.ok(ApiResponse.success(history, "Calculation history retrieved successfully"));
    }

    @DeleteMapping({"/api/tax/calculations/{id}", "/api/v1/tax/calculations/{id}"})
    public ResponseEntity<ApiResponse<Void>> deleteCalculation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        calculationService.deleteCalculation(id, principal);
        return ResponseEntity.ok(ApiResponse.success(null, "Assessment record deleted successfully"));
    }
}

package com.taxease.controller;

import com.taxease.dto.response.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.service.TaxRuleConfigService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public & User REST Controller for Reading Configured Tax Rules and Slabs.
 * Open to authenticated taxpayers and clients for read-only inspection.
 */
@RestController
@RequestMapping("/api/v1/tax-config")
@RequiredArgsConstructor
public class TaxRulePublicController {

    private final TaxRuleConfigService configService;

    @GetMapping("/financial-years")
    public ResponseEntity<ApiResponse<List<FinancialYearResponse>>> getActiveFinancialYears() {
        List<FinancialYearResponse> response = configService.getActiveFinancialYears();
        return ResponseEntity.ok(ApiResponse.success(response, "Active financial years retrieved successfully"));
    }

    @GetMapping("/regimes")
    public ResponseEntity<ApiResponse<List<TaxRegimeResponse>>> getTaxRegimes() {
        List<TaxRegimeResponse> response = configService.getAllTaxRegimes();
        return ResponseEntity.ok(ApiResponse.success(response, "Tax regimes retrieved successfully"));
    }

    @GetMapping("/slabs")
    public ResponseEntity<ApiResponse<List<TaxSlabResponse>>> getTaxSlabs(
            @RequestParam(defaultValue = "2024-25") String financialYear,
            @RequestParam(required = false) RegimeType regimeType) {
        List<TaxSlabResponse> response = configService.getTaxSlabs(financialYear, regimeType);
        return ResponseEntity.ok(ApiResponse.success(response, "Tax slabs retrieved successfully"));
    }

    @GetMapping("/rules")
    public ResponseEntity<ApiResponse<List<TaxRuleResponse>>> getTaxRules(
            @RequestParam(defaultValue = "2024-25") String financialYear,
            @RequestParam(required = false) RegimeType regimeType) {
        List<TaxRuleResponse> response = configService.getTaxRules(financialYear, regimeType);
        return ResponseEntity.ok(ApiResponse.success(response, "Tax rules retrieved successfully"));
    }

    @GetMapping("/deduction-rules")
    public ResponseEntity<ApiResponse<List<DeductionRuleResponse>>> getDeductionRules(
            @RequestParam(defaultValue = "2024-25") String financialYear,
            @RequestParam(required = false) RegimeType regimeType) {
        List<DeductionRuleResponse> response = configService.getDeductionRules(financialYear, regimeType);
        return ResponseEntity.ok(ApiResponse.success(response, "Deduction rules retrieved successfully"));
    }
}

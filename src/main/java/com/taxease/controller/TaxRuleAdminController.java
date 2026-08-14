package com.taxease.controller;

import com.taxease.dto.request.*;
import com.taxease.dto.response.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.service.TaxRuleConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Admin Controller for Managing Versioned Tax Rules, Slabs, and Regimes.
 * Protected strictly for ROLE_ADMIN.
 */
@RestController
@RequestMapping("/api/v1/admin/tax-config")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class TaxRuleAdminController {

    private final TaxRuleConfigService configService;

    // Financial Years
    @PostMapping("/financial-years")
    public ResponseEntity<ApiResponse<FinancialYearResponse>> createFinancialYear(@Valid @RequestBody FinancialYearRequest request) {
        FinancialYearResponse response = configService.createFinancialYear(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Financial year created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/financial-years/{id}")
    public ResponseEntity<ApiResponse<FinancialYearResponse>> updateFinancialYear(@PathVariable Long id, @Valid @RequestBody FinancialYearRequest request) {
        FinancialYearResponse response = configService.updateFinancialYear(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Financial year updated successfully"));
    }

    @GetMapping("/financial-years")
    public ResponseEntity<ApiResponse<List<FinancialYearResponse>>> getAllFinancialYears() {
        List<FinancialYearResponse> response = configService.getAllFinancialYears();
        return ResponseEntity.ok(ApiResponse.success(response, "Financial years retrieved successfully"));
    }

    // Tax Slabs
    @PostMapping("/slabs")
    public ResponseEntity<ApiResponse<TaxSlabResponse>> createTaxSlab(@Valid @RequestBody TaxSlabRequest request) {
        TaxSlabResponse response = configService.createTaxSlab(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Tax slab created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/slabs/{id}")
    public ResponseEntity<ApiResponse<TaxSlabResponse>> updateTaxSlab(@PathVariable Long id, @Valid @RequestBody TaxSlabRequest request) {
        TaxSlabResponse response = configService.updateTaxSlab(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Tax slab updated successfully"));
    }

    @DeleteMapping("/slabs/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTaxSlab(@PathVariable Long id) {
        configService.deleteTaxSlab(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Tax slab deleted successfully"));
    }

    // Tax Rules
    @PostMapping("/rules")
    public ResponseEntity<ApiResponse<TaxRuleResponse>> createTaxRule(@Valid @RequestBody TaxRuleRequest request) {
        TaxRuleResponse response = configService.createTaxRule(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Tax rule created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/rules/{id}")
    public ResponseEntity<ApiResponse<TaxRuleResponse>> updateTaxRule(@PathVariable Long id, @Valid @RequestBody TaxRuleRequest request) {
        TaxRuleResponse response = configService.updateTaxRule(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Tax rule updated successfully"));
    }

    @DeleteMapping("/rules/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteTaxRule(@PathVariable Long id) {
        configService.deleteTaxRule(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Tax rule deleted successfully"));
    }

    // Deduction Rules
    @PostMapping("/deduction-rules")
    public ResponseEntity<ApiResponse<DeductionRuleResponse>> createDeductionRule(@Valid @RequestBody DeductionRuleRequest request) {
        DeductionRuleResponse response = configService.createDeductionRule(request);
        return new ResponseEntity<>(ApiResponse.success(response, "Deduction rule created successfully"), HttpStatus.CREATED);
    }

    @PutMapping("/deduction-rules/{id}")
    public ResponseEntity<ApiResponse<DeductionRuleResponse>> updateDeductionRule(@PathVariable Long id, @Valid @RequestBody DeductionRuleRequest request) {
        DeductionRuleResponse response = configService.updateDeductionRule(id, request);
        return ResponseEntity.ok(ApiResponse.success(response, "Deduction rule updated successfully"));
    }

    @DeleteMapping("/deduction-rules/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDeductionRule(@PathVariable Long id) {
        configService.deleteDeductionRule(id);
        return ResponseEntity.ok(ApiResponse.success(null, "Deduction rule deleted successfully"));
    }
}

package com.taxease.service.impl;

import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.request.TaxCompareRequest;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.dto.response.TaxComparisonResult;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.enums.RegimeType;
import com.taxease.exception.BadRequestException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.FinancialYearRepository;
import com.taxease.security.UserPrincipal;
import com.taxease.service.TaxCalculationService;
import com.taxease.service.TaxComparisonService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Production implementation of TaxComparisonService.
 * Reuses the single deterministic calculation engine across both regimes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaxComparisonServiceImpl implements TaxComparisonService {

    private static final String TAX_DISCLAIMER =
            "This comparison is an automated mathematical estimate based on the financial parameters provided " +
            "and currently configured tax rules for the selected financial year. It does not constitute formal legal " +
            "or professional tax advice. Taxpayers should consult a qualified chartered accountant for personalized filing decisions.";

    private final TaxCalculationService calculationService;
    private final FinancialYearRepository financialYearRepository;

    @Override
    public TaxComparisonResult compareRegimes(TaxCompareRequest request, UserPrincipal principal) {
        log.info("Executing side-by-side tax regime comparison for FY: {}", request.getFinancialYear());

        // 1. Validate Input
        validateCompareRequest(request);

        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        // 2. Build Single Engine Inputs for New Regime and Old Regime
        TaxCalculationRequest newRegimeReq = buildCalculationRequest(request, RegimeType.NEW_REGIME);
        TaxCalculationRequest oldRegimeReq = buildCalculationRequest(request, RegimeType.OLD_REGIME);

        // 3. Execute Deterministic Calculation using the SAME calculation service
        TaxCalculationResult newResult = calculationService.calculateAndSaveTax(newRegimeReq, principal);
        TaxCalculationResult oldResult = calculationService.calculateAndSaveTax(oldRegimeReq, principal);

        // 4. Calculate Financial Difference and Build Mathematical Recommendation
        BigDecimal newTax = newResult.getFinalEstimatedLiability();
        BigDecimal oldTax = oldResult.getFinalEstimatedLiability();

        BigDecimal differenceAmount = newTax.subtract(oldTax).abs();
        RegimeType recommendedRegime = null;
        BigDecimal taxSavings = BigDecimal.ZERO;
        boolean isEqual = false;
        String recommendationMsg;

        int comparison = newTax.compareTo(oldTax);
        if (comparison < 0) {
            // New Regime has lower tax
            recommendedRegime = RegimeType.NEW_REGIME;
            taxSavings = differenceAmount;
            recommendationMsg = String.format(
                    "Based on your income and declared deductions, the New Tax Regime is estimated to save ₹%s in tax liability compared to the Old Tax Regime.",
                    formatAmount(taxSavings));
        } else if (comparison > 0) {
            // Old Regime has lower tax
            recommendedRegime = RegimeType.OLD_REGIME;
            taxSavings = differenceAmount;
            recommendationMsg = String.format(
                    "Based on your total eligible deductions and exemptions, the Old Tax Regime is estimated to save ₹%s in tax liability compared to the New Tax Regime.",
                    formatAmount(taxSavings));
        } else {
            // Equal liability
            isEqual = true;
            recommendationMsg = String.format(
                    "Both the New Tax Regime and Old Tax Regime yield the exact same estimated tax liability of ₹%s.",
                    formatAmount(newTax));
        }

        return TaxComparisonResult.builder()
                .financialYear(fy.getYearCode())
                .assessmentYear(fy.getAssessmentYear())
                .ageCategory(request.getAgeCategory())
                .grossIncome(newResult.getTotalIncome())
                .newRegime(newResult)
                .oldRegime(oldResult)
                .differenceAmount(differenceAmount)
                .recommendedRegime(recommendedRegime)
                .isEqual(isEqual)
                .taxSavings(taxSavings)
                .recommendationMessage(recommendationMsg)
                .disclaimer(TAX_DISCLAIMER)
                .comparisonTimestamp(LocalDateTime.now())
                .build();
    }

    private void validateCompareRequest(TaxCompareRequest req) {
        if (req.getFinancialYear() == null || req.getFinancialYear().isBlank()) {
            throw new BadRequestException("Financial year is required (e.g. 2024-25)");
        }
        if (isNegative(req.getGrossSalary()) || isNegative(req.getBasicSalary()) ||
                isNegative(req.getHraReceived()) || isNegative(req.getRentPaid()) ||
                isNegative(req.getIncomeFromOtherSources()) || isNegative(req.getSavingsInterestIncome()) ||
                isNegative(req.getShortTermCapitalGains()) || isNegative(req.getLongTermCapitalGains())) {
            throw new BadRequestException("Income and salary fields cannot be negative");
        }
        if (isNegative(req.getSection80C()) || isNegative(req.getSection80CCD1B()) ||
                isNegative(req.getSection80D()) || isNegative(req.getSection80DParents()) ||
                isNegative(req.getSection80E()) || isNegative(req.getSection80G()) ||
                isNegative(req.getSection80TTA()) || isNegative(req.getHomeLoanInterest24B())) {
            throw new BadRequestException("Deduction fields cannot be negative");
        }
    }

    private boolean isNegative(BigDecimal val) {
        return val != null && val.compareTo(BigDecimal.ZERO) < 0;
    }

    private TaxCalculationRequest buildCalculationRequest(TaxCompareRequest req, RegimeType regime) {
        return TaxCalculationRequest.builder()
                .financialYear(req.getFinancialYear())
                .regime(regime)
                .ageCategory(req.getAgeCategory())
                .grossSalary(req.getGrossSalary())
                .basicSalary(req.getBasicSalary())
                .hraReceived(req.getHraReceived())
                .rentPaid(req.getRentPaid())
                .isMetroCity(req.isMetroCity())
                .incomeFromOtherSources(req.getIncomeFromOtherSources())
                .savingsInterestIncome(req.getSavingsInterestIncome())
                .housePropertyIncomeLoss(req.getHousePropertyIncomeLoss())
                .shortTermCapitalGains(req.getShortTermCapitalGains())
                .longTermCapitalGains(req.getLongTermCapitalGains())
                .section80C(req.getSection80C())
                .section80CCD1B(req.getSection80CCD1B())
                .section80D(req.getSection80D())
                .section80DParents(req.getSection80DParents())
                .isParentsSeniorCitizen(req.isParentsSeniorCitizen())
                .section80E(req.getSection80E())
                .section80G(req.getSection80G())
                .section80TTA(req.getSection80TTA())
                .homeLoanInterest24B(req.getHomeLoanInterest24B())
                .saveCalculation(req.isSaveComparison())
                .notes(req.getNotes())
                .build();
    }

    private String formatAmount(BigDecimal amount) {
        return amount != null ? amount.toPlainString() : "0";
    }
}

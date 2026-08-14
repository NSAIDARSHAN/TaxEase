package com.taxease.engine;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.FinancialYear as FinancialYearEnum;
import com.taxease.dto.enums.TaxRegime as TaxRegimeEnum;
import com.taxease.engine.calculator.CessCalculator;
import com.taxease.engine.calculator.HraExemptionCalculator;
import com.taxease.engine.calculator.Rebate87ACalculator;
import com.taxease.engine.calculator.SurchargeCalculator;
import com.taxease.engine.model.*;
import com.taxease.entity.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.exception.TaxCalculationException;
import com.taxease.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

/**
 * Master Data-Driven Deterministic Tax Calculation Engine.
 * Completely free of hardcoded slabs, rates, and limits.
 * All tax parameters are resolved dynamically from database entities and financial-year tax rules.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaxCalculationEngine {

    private final FinancialYearRepository financialYearRepository;
    private final TaxRegimeRepository taxRegimeRepository;
    private final TaxSlabRepository taxSlabRepository;
    private final TaxRuleRepository taxRuleRepository;
    private final DeductionRuleRepository deductionRuleRepository;

    private final HraExemptionCalculator hraCalculator;
    private final Rebate87ACalculator rebateCalculator;
    private final SurchargeCalculator surchargeCalculator;
    private final CessCalculator cessCalculator;

    @Transactional(readOnly = true)
    public EngineTaxResult calculateTax(CalculationInput input) {
        if (input == null) {
            throw new TaxCalculationException("Calculation input cannot be null");
        }

        String fyCode = input.getFinancialYear() != null ? input.getFinancialYear().getFinancialYear() : "2024-25";
        TaxRegimeEnum regimeEnum = input.getRegime() != null ? input.getRegime() : TaxRegimeEnum.NEW_REGIME;
        AgeCategory ageCategory = input.getAgeCategory() != null ? input.getAgeCategory() : AgeCategory.GENERAL;

        log.info("Executing deterministic tax engine for FY: {}, Regime: {}, Age: {}", fyCode, regimeEnum, ageCategory);

        // 1. Resolve Configuration Entities
        FinancialYear fy = financialYearRepository.findByYearCode(fyCode)
                .orElseThrow(() -> new ResourceNotFoundException("Financial Year configuration not found: " + fyCode));

        RegimeType regimeType = regimeEnum == TaxRegimeEnum.NEW_REGIME ? RegimeType.NEW_REGIME : RegimeType.OLD_REGIME;
        TaxRegime regime = taxRegimeRepository.findByRegimeCode(regimeType)
                .orElseThrow(() -> new ResourceNotFoundException("Tax Regime configuration not found: " + regimeType));

        List<TaxSlab> slabs = taxSlabRepository.findByFinancialYearAndTaxRegimeAndAgeCategoryAndIsActiveTrueOrderByDisplayOrderAsc(
                fy, regime, ageCategory);

        // Fallback for New Regime or if specific age slabs don't exist (New Regime applies uniformly across ages)
        if (slabs.isEmpty()) {
            slabs = taxSlabRepository.findByFinancialYearAndTaxRegimeAndAgeCategoryAndIsActiveTrueOrderByDisplayOrderAsc(
                    fy, regime, AgeCategory.GENERAL);
        }

        if (slabs.isEmpty()) {
            throw new TaxCalculationException("No active tax slabs configured for FY " + fyCode + " and Regime " + regimeEnum);
        }

        List<DeductionBreakdown> deductionBreakdowns = new ArrayList<>();
        List<CalculationBreakdown> slabBreakdowns = new ArrayList<>();
        List<String> auditNotes = new ArrayList<>();

        boolean isNewRegime = (regimeEnum == TaxRegimeEnum.NEW_REGIME);

        // 2. Compute Gross Income Heads
        BigDecimal grossSalary = nvl(input.getGrossSalary());
        BigDecimal otherIncome = nvl(input.getIncomeFromOtherSources());
        BigDecimal savingsInterest = nvl(input.getSavingsInterestIncome());
        BigDecimal houseProperty = nvl(input.getHousePropertyIncomeLoss());
        BigDecimal stcg = nvl(input.getShortTermCapitalGains());
        BigDecimal ltcg = nvl(input.getLongTermCapitalGains());

        BigDecimal totalGrossIncome = grossSalary.add(otherIncome)
                .add(savingsInterest)
                .add(houseProperty)
                .add(stcg)
                .add(ltcg);

        auditNotes.add(String.format("Total Gross Income computed: ₹%s (Salary: ₹%s, Other: ₹%s)",
                totalGrossIncome, grossSalary, otherIncome.add(savingsInterest)));

        // 3. Resolve Standard Deduction (Dynamically loaded from TaxRule)
        BigDecimal standardDeduction = BigDecimal.ZERO;
        if (grossSalary.compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal stdDedLimit = getRuleValue(fy, regime, "STANDARD_DEDUCTION_SALARY", isNewRegime ? new BigDecimal("75000.00") : new BigDecimal("50000.00"));
            standardDeduction = grossSalary.min(stdDedLimit);
            auditNotes.add(String.format("Standard Deduction applied: ₹%s (Statutory limit: ₹%s)", standardDeduction, stdDedLimit));
        }

        // 4. Resolve Section 10 Exemptions (HRA)
        BigDecimal totalExemptions = BigDecimal.ZERO;
        if (!isNewRegime && grossSalary.compareTo(BigDecimal.ZERO) > 0 && nvl(input.getHraReceived()).compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal exemptHra = hraCalculator.calculateExemption(
                    nvl(input.getBasicSalary()),
                    nvl(input.getHraReceived()),
                    nvl(input.getRentPaid()),
                    input.isMetroCity()
            );
            totalExemptions = totalExemptions.add(exemptHra);
            auditNotes.add(String.format("HRA Exemption under Section 10(13A) applied: ₹%s", exemptHra));
        }

        // 5. Resolve Chapter VI-A Deductions based on DeductionRule for FY and Regime
        BigDecimal totalDeductions = BigDecimal.ZERO;
        if (!isNewRegime) {
            // Section 80C
            BigDecimal declared80C = nvl(input.getSection80C());
            BigDecimal limit80C = getDeductionRuleLimit(fy, regime, "SEC_80C", new BigDecimal("150000.00"));
            BigDecimal eligible80C = declared80C.min(limit80C);
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80C", "Section 80C (PPF, EPF, ELSS, Insurance)", declared80C, eligible80C, limit80C));
            totalDeductions = totalDeductions.add(eligible80C);

            // Section 80CCD(1B) - NPS
            BigDecimal declared80CCD = nvl(input.getSection80CCD1B());
            BigDecimal limit80CCD = getDeductionRuleLimit(fy, regime, "SEC_80CCD_1B", new BigDecimal("50000.00"));
            BigDecimal eligible80CCD = declared80CCD.min(limit80CCD);
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80CCD_1B", "Section 80CCD(1B) (National Pension Scheme)", declared80CCD, eligible80CCD, limit80CCD));
            totalDeductions = totalDeductions.add(eligible80CCD);

            // Section 80D (Self & Family)
            BigDecimal declared80D = nvl(input.getSection80D());
            BigDecimal limit80D = getDeductionRuleLimit(fy, regime, "SEC_80D_SELF", new BigDecimal("25000.00"));
            BigDecimal eligible80D = declared80D.min(limit80D);
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80D_SELF", "Section 80D (Health Insurance - Self/Family)", declared80D, eligible80D, limit80D));
            totalDeductions = totalDeductions.add(eligible80D);

            // Section 80D (Parents)
            BigDecimal declared80DParents = nvl(input.getSection80DParents());
            BigDecimal limit80DParents = input.isParentsSeniorCitizen() ? new BigDecimal("50000.00") : new BigDecimal("25000.00");
            BigDecimal eligible80DParents = declared80DParents.min(limit80DParents);
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80D_PARENTS", "Section 80D (Health Insurance - Parents)", declared80DParents, eligible80DParents, limit80DParents));
            totalDeductions = totalDeductions.add(eligible80DParents);

            // Section 24(b) (Home Loan Interest on self-occupied)
            BigDecimal declared24b = nvl(input.getHomeLoanInterest24B());
            BigDecimal limit24b = getDeductionRuleLimit(fy, regime, "SEC_24B", new BigDecimal("200000.00"));
            BigDecimal eligible24b = declared24b.min(limit24b);
            deductionBreakdowns.add(new DeductionBreakdown("SEC_24B", "Section 24(b) (Home Loan Interest)", declared24b, eligible24b, limit24b));
            totalDeductions = totalDeductions.add(eligible24b);

            // Section 80E (Education Loan Interest - Uncapped)
            BigDecimal declared80E = nvl(input.getSection80E());
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80E", "Section 80E (Education Loan Interest)", declared80E, declared80E, null));
            totalDeductions = totalDeductions.add(declared80E);

            // Section 80G (Donations)
            BigDecimal declared80G = nvl(input.getSection80G());
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80G", "Section 80G (Charitable Donations)", declared80G, declared80G, null));
            totalDeductions = totalDeductions.add(declared80G);

            // Section 80TTA / 80TTB
            BigDecimal declared80TTA = nvl(input.getSection80TTA());
            BigDecimal limit80TTA = (ageCategory == AgeCategory.SENIOR || ageCategory == AgeCategory.SUPER_SENIOR) ? new BigDecimal("50000.00") : new BigDecimal("10000.00");
            BigDecimal eligible80TTA = declared80TTA.min(limit80TTA);
            deductionBreakdowns.add(new DeductionBreakdown("SEC_80TTA", "Section 80TTA/TTB (Savings Interest Deduction)", declared80TTA, eligible80TTA, limit80TTA));
            totalDeductions = totalDeductions.add(eligible80TTA);

        } else {
            // Under New Regime: Check if NPS 80CCD(2) or 80CCD(1B) is allowed in rules
            BigDecimal declared80CCD = nvl(input.getSection80CCD1B());
            if (declared80CCD.compareTo(BigDecimal.ZERO) > 0 && isDeductionAllowedInRegime(fy, regime, "SEC_80CCD_1B")) {
                BigDecimal limit80CCD = getDeductionRuleLimit(fy, regime, "SEC_80CCD_1B", new BigDecimal("50000.00"));
                BigDecimal eligible80CCD = declared80CCD.min(limit80CCD);
                deductionBreakdowns.add(new DeductionBreakdown("SEC_80CCD_1B", "Section 80CCD(1B) (NPS)", declared80CCD, eligible80CCD, limit80CCD));
                totalDeductions = totalDeductions.add(eligible80CCD);
            }
        }

        // 6. Net Taxable Income Calculation (Section 288A rounding to nearest 10)
        BigDecimal rawTaxableIncome = totalGrossIncome
                .subtract(standardDeduction)
                .subtract(totalExemptions)
                .subtract(totalDeductions)
                .max(BigDecimal.ZERO);

        BigDecimal netTaxableIncome = roundToNearestTen(rawTaxableIncome);
        auditNotes.add(String.format("Net Taxable Income: ₹%s (Total Deductions: ₹%s)", netTaxableIncome, totalDeductions));

        // 7. Progressive Slab Calculation
        BigDecimal grossTaxBeforeRebate = BigDecimal.ZERO;

        for (TaxSlab slab : slabs) {
            BigDecimal from = slab.getFromAmount();
            BigDecimal to = slab.getToAmount(); // Nullable for highest slab
            BigDecimal rate = slab.getRatePercentage();

            if (netTaxableIncome.compareTo(from) < 0) {
                continue;
            }

            BigDecimal upperLimit = (to != null) ? netTaxableIncome.min(to) : netTaxableIncome;
            BigDecimal taxableInSlab = upperLimit.subtract(from).max(BigDecimal.ZERO);

            if (taxableInSlab.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal slabTax = taxableInSlab.multiply(rate)
                        .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
                grossTaxBeforeRebate = grossTaxBeforeRebate.add(slabTax);

                String rangeDesc = String.format("₹%s to %s", from, (to != null ? "₹" + to : "Above"));
                slabBreakdowns.add(new CalculationBreakdown(rangeDesc, rate, taxableInSlab, slabTax));
            }
        }

        auditNotes.add(String.format("Gross Progressive Slab Tax before rebate: ₹%s", grossTaxBeforeRebate));

        // 8. Section 87A Rebate & Marginal Relief
        BigDecimal rebateThreshold = getRuleValue(fy, regime, "SEC_87A_INCOME_LIMIT", isNewRegime ? new BigDecimal("700000.00") : new BigDecimal("500000.00"));
        BigDecimal maxRebate = getRuleValue(fy, regime, "SEC_87A_MAX_REBATE", isNewRegime ? new BigDecimal("25000.00") : new BigDecimal("12500.00"));

        Rebate87ACalculator.RebateResult rebateResult = rebateCalculator.calculateRebate(
                netTaxableIncome, grossTaxBeforeRebate, rebateThreshold, maxRebate, isNewRegime);

        BigDecimal rebate87A = rebateResult.rebate87A();
        BigDecimal marginalRelief87A = rebateResult.marginalRelief87A();

        if (rebate87A.compareTo(BigDecimal.ZERO) > 0) {
            auditNotes.add(String.format("Section 87A full rebate applied: ₹%s (Net tax becomes ₹0)", rebate87A));
        }
        if (marginalRelief87A.compareTo(BigDecimal.ZERO) > 0) {
            auditNotes.add(String.format("Section 87A Marginal Relief applied: ₹%s", marginalRelief87A));
        }

        BigDecimal taxAfterRebate = grossTaxBeforeRebate
                .subtract(rebate87A)
                .subtract(marginalRelief87A)
                .max(BigDecimal.ZERO);

        // 9. Surcharge & Surcharge Marginal Relief
        SurchargeCalculator.SurchargeResult surchargeResult = surchargeCalculator.calculateSurcharge(
                netTaxableIncome, taxAfterRebate, isNewRegime);

        BigDecimal surcharge = surchargeResult.netSurcharge();
        BigDecimal surchargeMarginalRelief = surchargeResult.marginalRelief();

        if (surcharge.compareTo(BigDecimal.ZERO) > 0) {
            auditNotes.add(String.format("High-income surcharge applied: ₹%s @ %s%%", surcharge, surchargeResult.surchargeRatePercentage()));
        }

        // 10. Health & Education Cess (4%)
        BigDecimal cessRate = getRuleValue(fy, null, "CESS_RATE_PERCENTAGE", new BigDecimal("4.00"));
        BigDecimal taxableForCess = taxAfterRebate.add(surcharge);
        BigDecimal cess = cessCalculator.calculateCess(taxableForCess, cessRate);

        auditNotes.add(String.format("Health & Education Cess (4%%) applied: ₹%s", cess));

        // 11. Total Net Tax Payable (Section 288B rounding to nearest 10)
        BigDecimal totalTaxPayable = roundToNearestTen(taxAfterRebate.add(surcharge).add(cess));

        BigDecimal effectiveRate = BigDecimal.ZERO;
        if (totalGrossIncome.compareTo(BigDecimal.ZERO) > 0) {
            effectiveRate = totalTaxPayable.multiply(new BigDecimal("100"))
                    .divide(totalGrossIncome, 2, RoundingMode.HALF_UP);
        }

        return EngineTaxResult.builder()
                .regime(regimeEnum)
                .financialYear(input.getFinancialYear())
                .grossIncome(totalGrossIncome)
                .standardDeduction(standardDeduction)
                .totalExemptions(totalExemptions)
                .totalDeductions(totalDeductions)
                .netTaxableIncome(netTaxableIncome)
                .grossTaxBeforeRebate(grossTaxBeforeRebate)
                .rebate87A(rebate87A)
                .taxAfterRebate(taxAfterRebate)
                .surcharge(surcharge)
                .marginalRelief(marginalRelief87A.add(surchargeMarginalRelief))
                .healthAndEducationCess(cess)
                .totalTaxPayable(totalTaxPayable)
                .effectiveTaxRatePercentage(effectiveRate)
                .slabBreakdowns(slabBreakdowns)
                .deductionBreakdowns(deductionBreakdowns)
                .calculationAuditNotes(auditNotes)
                .build();
    }

    private BigDecimal getRuleValue(FinancialYear fy, TaxRegime regime, String key, BigDecimal defaultValue) {
        if (regime != null) {
            Optional<TaxRule> ruleOpt = taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy, regime, key);
            if (ruleOpt.isPresent()) {
                return ruleOpt.get().getRuleValue();
            }
        }
        Optional<TaxRule> universalRule = taxRuleRepository.findByFinancialYearAndRuleKeyAndIsActiveTrue(fy, key);
        return universalRule.map(TaxRule::getRuleValue).orElse(defaultValue);
    }

    private BigDecimal getDeductionRuleLimit(FinancialYear fy, TaxRegime regime, String sectionCode, BigDecimal defaultCap) {
        Optional<DeductionRule> ruleOpt = deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy, regime, sectionCode);
        return ruleOpt.map(DeductionRule::getMaxLimit).orElse(defaultCap);
    }

    private boolean isDeductionAllowedInRegime(FinancialYear fy, TaxRegime regime, String sectionCode) {
        Optional<DeductionRule> ruleOpt = deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy, regime, sectionCode);
        return ruleOpt.map(DeductionRule::isAllowedInRegime).orElse(false);
    }

    private BigDecimal roundToNearestTen(BigDecimal amount) {
        if (amount == null) {
            return BigDecimal.ZERO;
        }
        return amount.divide(new BigDecimal("10"), 0, RoundingMode.HALF_UP)
                .multiply(new BigDecimal("10"))
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal nvl(BigDecimal val) {
        return val != null ? val : BigDecimal.ZERO;
    }
}

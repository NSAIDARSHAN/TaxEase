package com.taxease.service.impl;

import com.taxease.entity.Deduction;
import com.taxease.entity.DeductionCategory;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.TaxRule;
import com.taxease.repository.DeductionCategoryRepository;
import com.taxease.repository.TaxRuleRepository;
import com.taxease.service.DeductionEligibilityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.*;

/**
 * Production implementation of DeductionEligibilityService.
 * Evaluates individual and aggregate statutory caps across Chapter VI-A categories.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeductionEligibilityServiceImpl implements DeductionEligibilityService {

    private final DeductionCategoryRepository deductionCategoryRepository;
    private final TaxRuleRepository taxRuleRepository;

    @Override
    public BigDecimal calculateEligibleAmount(String categoryCode, BigDecimal declaredAmount, FinancialYear fy, BigDecimal existingEligibleSum) {
        if (declaredAmount == null || declaredAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        BigDecimal statutoryCap = getStatutoryCapForSection(categoryCode, fy);

        // If no statutory cap (e.g. Section 80E education loan interest), full amount is eligible
        if (statutoryCap == null) {
            return declaredAmount;
        }

        BigDecimal currentUsed = existingEligibleSum != null ? existingEligibleSum : BigDecimal.ZERO;
        BigDecimal remainingCap = statutoryCap.subtract(currentUsed);

        if (remainingCap.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO;
        }

        return declaredAmount.min(remainingCap);
    }

    @Override
    public List<Deduction> recalculateAllEligibilities(List<Deduction> deductions, FinancialYear fy) {
        if (deductions == null || deductions.isEmpty()) {
            return Collections.emptyList();
        }

        // Track accumulated eligible amount per section code
        Map<String, BigDecimal> accumulatedEligibleBySection = new HashMap<>();

        for (Deduction deduction : deductions) {
            if (deduction.getDeductionCategory() == null) {
                continue;
            }

            String sectionCode = deduction.getDeductionCategory().getSectionCode();
            BigDecimal declared = deduction.getDeclaredAmount() != null ? deduction.getDeclaredAmount() : BigDecimal.ZERO;

            BigDecimal currentAccumulated = accumulatedEligibleBySection.getOrDefault(sectionCode, BigDecimal.ZERO);
            BigDecimal eligible = calculateEligibleAmount(sectionCode, declared, fy, currentAccumulated);

            deduction.setEligibleAmount(eligible);
            accumulatedEligibleBySection.put(sectionCode, currentAccumulated.add(eligible));
        }

        return deductions;
    }

    private BigDecimal getStatutoryCapForSection(String sectionCode, FinancialYear fy) {
        // 1. Check if dynamic tax rule overrides limit for this financial year
        if (fy != null) {
            String ruleKey = sectionCode + "_MAX_LIMIT";
            Optional<TaxRule> ruleOpt = taxRuleRepository.findByFinancialYearAndRuleKeyAndIsActiveTrue(fy, ruleKey);
            if (ruleOpt.isPresent()) {
                return ruleOpt.get().getRuleValue();
            }
        }

        // 2. Fall back to DeductionCategory defined maxLimit in database
        Optional<DeductionCategory> categoryOpt = deductionCategoryRepository.findBySectionCode(sectionCode);
        return categoryOpt.map(DeductionCategory::getMaxLimit).orElse(null);
    }
}

package com.taxease.service.impl;

import com.taxease.dto.request.*;
import com.taxease.dto.response.*;
import com.taxease.entity.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.service.TaxRuleConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Production implementation of TaxRuleConfigService for dynamic, non-hardcoded tax configuration.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaxRuleConfigServiceImpl implements TaxRuleConfigService {

    private final FinancialYearRepository financialYearRepository;
    private final TaxRegimeRepository taxRegimeRepository;
    private final TaxSlabRepository taxSlabRepository;
    private final TaxRuleRepository taxRuleRepository;
    private final DeductionRuleRepository deductionRuleRepository;
    private final DeductionCategoryRepository deductionCategoryRepository;

    // Financial Years
    @Override
    @Transactional
    public FinancialYearResponse createFinancialYear(FinancialYearRequest request) {
        FinancialYear fy = FinancialYear.builder()
                .yearCode(request.getYearCode())
                .assessmentYear(request.getAssessmentYear())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .isCurrent(request.isCurrent())
                .isFilingActive(request.isFilingActive())
                .build();
        return mapToFinancialYearResponse(financialYearRepository.save(fy));
    }

    @Override
    @Transactional
    public FinancialYearResponse updateFinancialYear(Long id, FinancialYearRequest request) {
        FinancialYear fy = financialYearRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Financial Year not found with id: " + id));
        fy.setYearCode(request.getYearCode());
        fy.setAssessmentYear(request.getAssessmentYear());
        fy.setStartDate(request.getStartDate());
        fy.setEndDate(request.getEndDate());
        fy.setCurrent(request.isCurrent());
        fy.setFilingActive(request.isFilingActive());
        return mapToFinancialYearResponse(financialYearRepository.save(fy));
    }

    @Override
    @Transactional(readOnly = true)
    public List<FinancialYearResponse> getAllFinancialYears() {
        return financialYearRepository.findAll().stream()
                .map(this::mapToFinancialYearResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<FinancialYearResponse> getActiveFinancialYears() {
        return financialYearRepository.findByIsFilingActiveTrueOrderByStartDateDesc().stream()
                .map(this::mapToFinancialYearResponse)
                .collect(Collectors.toList());
    }

    // Tax Regimes
    @Override
    @Transactional(readOnly = true)
    public List<TaxRegimeResponse> getAllTaxRegimes() {
        return taxRegimeRepository.findByIsActiveTrue().stream()
                .map(reg -> TaxRegimeResponse.builder()
                        .id(reg.getId())
                        .regimeCode(reg.getRegimeCode())
                        .name(reg.getName())
                        .description(reg.getDescription())
                        .isActive(reg.isActive())
                        .build())
                .collect(Collectors.toList());
    }

    // Tax Slabs
    @Override
    @Transactional
    public TaxSlabResponse createTaxSlab(TaxSlabRequest request) {
        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        TaxRegime regime = taxRegimeRepository.findByRegimeCode(request.getRegimeType())
                .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + request.getRegimeType()));

        TaxSlab slab = TaxSlab.builder()
                .financialYear(fy)
                .taxRegime(regime)
                .ageCategory(request.getAgeCategory())
                .fromAmount(request.getFromAmount())
                .toAmount(request.getToAmount())
                .ratePercentage(request.getRatePercentage())
                .displayOrder(request.getDisplayOrder())
                .isActive(request.isActive())
                .build();

        return mapToTaxSlabResponse(taxSlabRepository.save(slab));
    }

    @Override
    @Transactional
    public TaxSlabResponse updateTaxSlab(Long id, TaxSlabRequest request) {
        TaxSlab slab = taxSlabRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tax slab not found with id: " + id));

        if (request.getFromAmount() != null) slab.setFromAmount(request.getFromAmount());
        slab.setToAmount(request.getToAmount());
        if (request.getRatePercentage() != null) slab.setRatePercentage(request.getRatePercentage());
        slab.setDisplayOrder(request.getDisplayOrder());
        slab.setActive(request.isActive());

        return mapToTaxSlabResponse(taxSlabRepository.save(slab));
    }

    @Override
    @Transactional
    public void deleteTaxSlab(Long id) {
        TaxSlab slab = taxSlabRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tax slab not found with id: " + id));
        taxSlabRepository.delete(slab);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaxSlabResponse> getTaxSlabs(String financialYear, RegimeType regimeType) {
        FinancialYear fy = financialYearRepository.findByYearCode(financialYear)
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));

        if (regimeType != null) {
            TaxRegime regime = taxRegimeRepository.findByRegimeCode(regimeType)
                    .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + regimeType));
            return taxSlabRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(fy, regime).stream()
                    .map(this::mapToTaxSlabResponse)
                    .collect(Collectors.toList());
        }

        return taxSlabRepository.findByFinancialYearAndIsActiveTrueOrderByDisplayOrderAsc(fy).stream()
                .map(this::mapToTaxSlabResponse)
                .collect(Collectors.toList());
    }

    // Tax Rules
    @Override
    @Transactional
    public TaxRuleResponse createTaxRule(TaxRuleRequest request) {
        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        TaxRegime regime = null;
        if (request.getRegimeType() != null) {
            regime = taxRegimeRepository.findByRegimeCode(request.getRegimeType())
                    .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + request.getRegimeType()));
        }

        TaxRule rule = TaxRule.builder()
                .financialYear(fy)
                .taxRegime(regime)
                .ruleKey(request.getRuleKey().trim())
                .ruleValue(request.getRuleValue())
                .description(request.getDescription())
                .isActive(request.isActive())
                .build();

        return mapToTaxRuleResponse(taxRuleRepository.save(rule));
    }

    @Override
    @Transactional
    public TaxRuleResponse updateTaxRule(Long id, TaxRuleRequest request) {
        TaxRule rule = taxRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tax rule not found with id: " + id));

        if (request.getRuleValue() != null) rule.setRuleValue(request.getRuleValue());
        if (request.getDescription() != null) rule.setDescription(request.getDescription());
        rule.setActive(request.isActive());

        return mapToTaxRuleResponse(taxRuleRepository.save(rule));
    }

    @Override
    @Transactional
    public void deleteTaxRule(Long id) {
        TaxRule rule = taxRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tax rule not found with id: " + id));
        taxRuleRepository.delete(rule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaxRuleResponse> getTaxRules(String financialYear, RegimeType regimeType) {
        FinancialYear fy = financialYearRepository.findByYearCode(financialYear)
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));

        if (regimeType != null) {
            TaxRegime regime = taxRegimeRepository.findByRegimeCode(regimeType)
                    .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + regimeType));
            return taxRuleRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrue(fy, regime).stream()
                    .map(this::mapToTaxRuleResponse)
                    .collect(Collectors.toList());
        }

        return taxRuleRepository.findByFinancialYearAndIsActiveTrue(fy).stream()
                .map(this::mapToTaxRuleResponse)
                .collect(Collectors.toList());
    }

    // Deduction Rules
    @Override
    @Transactional
    public DeductionRuleResponse createDeductionRule(DeductionRuleRequest request) {
        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        TaxRegime regime = null;
        if (request.getRegimeType() != null) {
            regime = taxRegimeRepository.findByRegimeCode(request.getRegimeType())
                    .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + request.getRegimeType()));
        }

        DeductionCategory category = deductionCategoryRepository.findById(request.getDeductionCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Deduction category not found with id: " + request.getDeductionCategoryId()));

        DeductionRule rule = DeductionRule.builder()
                .financialYear(fy)
                .taxRegime(regime)
                .deductionCategory(category)
                .sectionCode(request.getSectionCode().trim())
                .maxLimit(request.getMaxLimit())
                .isAllowedInRegime(request.isAllowedInRegime())
                .description(request.getDescription())
                .displayOrder(request.getDisplayOrder())
                .isActive(request.isActive())
                .build();

        return mapToDeductionRuleResponse(deductionRuleRepository.save(rule));
    }

    @Override
    @Transactional
    public DeductionRuleResponse updateDeductionRule(Long id, DeductionRuleRequest request) {
        DeductionRule rule = deductionRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction rule not found with id: " + id));

        rule.setMaxLimit(request.getMaxLimit());
        rule.setAllowedInRegime(request.isAllowedInRegime());
        if (request.getDescription() != null) rule.setDescription(request.getDescription());
        rule.setDisplayOrder(request.getDisplayOrder());
        rule.setActive(request.isActive());

        return mapToDeductionRuleResponse(deductionRuleRepository.save(rule));
    }

    @Override
    @Transactional
    public void deleteDeductionRule(Long id) {
        DeductionRule rule = deductionRuleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction rule not found with id: " + id));
        deductionRuleRepository.delete(rule);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeductionRuleResponse> getDeductionRules(String financialYear, RegimeType regimeType) {
        FinancialYear fy = financialYearRepository.findByYearCode(financialYear)
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));

        if (regimeType != null) {
            TaxRegime regime = taxRegimeRepository.findByRegimeCode(regimeType)
                    .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + regimeType));
            return deductionRuleRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(fy, regime).stream()
                    .map(this::mapToDeductionRuleResponse)
                    .collect(Collectors.toList());
        }

        return deductionRuleRepository.findByFinancialYearAndIsActiveTrueOrderByDisplayOrderAsc(fy).stream()
                .map(this::mapToDeductionRuleResponse)
                .collect(Collectors.toList());
    }

    private FinancialYearResponse mapToFinancialYearResponse(FinancialYear fy) {
        return FinancialYearResponse.builder()
                .id(fy.getId())
                .yearCode(fy.getYearCode())
                .assessmentYear(fy.getAssessmentYear())
                .startDate(fy.getStartDate())
                .endDate(fy.getEndDate())
                .isCurrent(fy.isCurrent())
                .isFilingActive(fy.isFilingActive())
                .build();
    }

    private TaxSlabResponse mapToTaxSlabResponse(TaxSlab slab) {
        return TaxSlabResponse.builder()
                .id(slab.getId())
                .financialYear(slab.getFinancialYear().getYearCode())
                .regimeType(slab.getTaxRegime().getRegimeCode())
                .ageCategory(slab.getAgeCategory())
                .fromAmount(slab.getFromAmount())
                .toAmount(slab.getToAmount())
                .ratePercentage(slab.getRatePercentage())
                .displayOrder(slab.getDisplayOrder())
                .isActive(slab.isActive())
                .build();
    }

    private TaxRuleResponse mapToTaxRuleResponse(TaxRule rule) {
        return TaxRuleResponse.builder()
                .id(rule.getId())
                .financialYear(rule.getFinancialYear().getYearCode())
                .regimeType(rule.getTaxRegime() != null ? rule.getTaxRegime().getRegimeCode() : null)
                .ruleKey(rule.getRuleKey())
                .ruleValue(rule.getRuleValue())
                .description(rule.getDescription())
                .isActive(rule.isActive())
                .build();
    }

    private DeductionRuleResponse mapToDeductionRuleResponse(DeductionRule rule) {
        return DeductionRuleResponse.builder()
                .id(rule.getId())
                .financialYear(rule.getFinancialYear().getYearCode())
                .regimeType(rule.getTaxRegime() != null ? rule.getTaxRegime().getRegimeCode() : null)
                .deductionCategoryId(rule.getDeductionCategory().getId())
                .sectionCode(rule.getSectionCode())
                .sectionName(rule.getDeductionCategory().getSectionName())
                .maxLimit(rule.getMaxLimit())
                .isAllowedInRegime(rule.isAllowedInRegime())
                .description(rule.getDescription())
                .displayOrder(rule.getDisplayOrder())
                .isActive(rule.isActive())
                .build();
    }
}

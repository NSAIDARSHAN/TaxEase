package com.taxease.service.impl;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.FinancialYear as FinancialYearEnum;
import com.taxease.dto.enums.TaxRegime as TaxRegimeEnum;
import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.response.TaxCalculationResult;
import com.taxease.dto.response.TaxCalculationSummaryResponse;
import com.taxease.engine.TaxCalculationEngine;
import com.taxease.engine.model.CalculationBreakdown;
import com.taxease.engine.model.CalculationInput;
import com.taxease.engine.model.DeductionBreakdown;
import com.taxease.engine.model.EngineTaxResult;
import com.taxease.entity.*;
import com.taxease.entity.enums.AuditActionType;
import com.taxease.entity.enums.RegimeType;
import com.taxease.entity.enums.TaxComponentType;
import com.taxease.exception.BadRequestException;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.TaxCalculationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Production implementation of TaxCalculationService.
 * Coordinates input validation, deterministic engine calculation, and persistence.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaxCalculationServiceImpl implements TaxCalculationService {

    private final TaxCalculationEngine calculationEngine;
    private final TaxCalculationRepository taxCalculationRepository;
    private final FinancialYearRepository financialYearRepository;
    private final TaxRegimeRepository taxRegimeRepository;
    private final TaxComponentRepository taxComponentRepository;
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;
    private final ResourceOwnershipGuard ownershipGuard;

    @Override
    @Transactional
    public TaxCalculationResult calculateAndSaveTax(TaxCalculationRequest request, UserPrincipal principal) {
        log.info("Processing tax calculation request for FY: {}, Regime: {}", request.getFinancialYear(), request.getRegime());

        // 1. Validate Input
        validateCalculationRequest(request);

        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        TaxRegime regime = taxRegimeRepository.findByRegimeCode(request.getRegime())
                .orElseThrow(() -> new ResourceNotFoundException("Tax regime not found: " + request.getRegime()));

        // 2. Build CalculationInput for Engine
        CalculationInput engineInput = buildEngineInput(request);

        // 3. Execute Deterministic Java Calculation Engine
        EngineTaxResult engineResult = calculationEngine.calculateTax(engineInput);

        // 4. Persist Calculation if authenticated and requested
        TaxCalculation savedCalculation = null;
        if (principal != null && request.isSaveCalculation()) {
            User user = userRepository.findById(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

            TaxCalculation calculation = TaxCalculation.builder()
                    .user(user)
                    .financialYear(fy)
                    .taxRegime(regime)
                    .grossIncome(engineResult.getGrossIncome())
                    .standardDeduction(engineResult.getStandardDeduction())
                    .totalExemptions(engineResult.getTotalExemptions())
                    .totalDeductions(engineResult.getTotalDeductions())
                    .netTaxableIncome(engineResult.getNetTaxableIncome())
                    .grossTax(engineResult.getGrossTaxBeforeRebate())
                    .rebate87A(engineResult.getRebate87A())
                    .surcharge(engineResult.getSurcharge())
                    .cess(engineResult.getHealthAndEducationCess())
                    .totalTaxPayable(engineResult.getTotalTaxPayable())
                    .effectiveTaxRate(engineResult.getEffectiveTaxRatePercentage())
                    .notes(request.getNotes())
                    .build();

            // Populate Line-Item Details
            populateCalculationDetails(calculation, engineResult);

            savedCalculation = taxCalculationRepository.save(calculation);

            // Audit log
            auditLogRepository.save(AuditLog.builder()
                    .user(user)
                    .action(AuditActionType.TAX_CALCULATION)
                    .entityName("TaxCalculation")
                    .entityId(savedCalculation.getId())
                    .details(String.format("Tax calculated for FY %s under %s. Total Payable: ₹%s",
                            fy.getYearCode(), regime.getName(), engineResult.getTotalTaxPayable()))
                    .build());
        }

        // 5. Map and Return Verifiable Result
        return mapToCalculationResult(request, fy, regime, engineResult, savedCalculation);
    }

    @Override
    @Transactional(readOnly = true)
    public TaxCalculationResult getCalculationById(Long id, UserPrincipal principal) {
        TaxCalculation calculation = taxCalculationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tax calculation not found with id: " + id));

        ownershipGuard.verifyOwnership(calculation.getUser().getId(), principal);
        return mapEntityToResult(calculation);
    }

    @Override
    @Transactional(readOnly = true)
    public TaxCalculationResult getCalculationByUuid(String uuid, UserPrincipal principal) {
        TaxCalculation calculation = taxCalculationRepository.findByUuid(uuid)
                .orElseThrow(() -> new ResourceNotFoundException("Tax calculation not found with uuid: " + uuid));

        ownershipGuard.verifyOwnership(calculation.getUser().getId(), principal);
        return mapEntityToResult(calculation);
    }

    @Override
    @Transactional(readOnly = true)
    public List<TaxCalculationSummaryResponse> getUserCalculationHistory(String financialYear, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        List<TaxCalculation> calculations;
        if (financialYear != null && !financialYear.isBlank()) {
            FinancialYear fy = financialYearRepository.findByYearCode(financialYear.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));
            calculations = taxCalculationRepository.findByUserAndFinancialYear(user, fy);
        } else {
            calculations = taxCalculationRepository.findByUser(user);
        }

        return calculations.stream()
                .map(c -> TaxCalculationSummaryResponse.builder()
                        .id(c.getId())
                        .uuid(c.getUuid())
                        .financialYear(c.getFinancialYear().getYearCode())
                        .assessmentYear(c.getFinancialYear().getAssessmentYear())
                        .regime(c.getTaxRegime().getRegimeCode())
                        .grossIncome(c.getGrossIncome())
                        .netTaxableIncome(c.getNetTaxableIncome())
                        .totalTaxPayable(c.getTotalTaxPayable())
                        .effectiveTaxRate(c.getEffectiveTaxRate())
                        .createdAt(c.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    private void validateCalculationRequest(TaxCalculationRequest request) {
        if (request.getFinancialYear() == null || request.getFinancialYear().isBlank()) {
            throw new BadRequestException("Financial year is required (e.g. 2024-25)");
        }
        if (request.getRegime() == null) {
            throw new BadRequestException("Tax regime is required (NEW_REGIME or OLD_REGIME)");
        }
        // Validate negative income amounts
        if (isNegative(request.getGrossSalary()) || isNegative(request.getBasicSalary()) ||
                isNegative(request.getHraReceived()) || isNegative(request.getRentPaid()) ||
                isNegative(request.getIncomeFromOtherSources()) || isNegative(request.getSavingsInterestIncome()) ||
                isNegative(request.getShortTermCapitalGains()) || isNegative(request.getLongTermCapitalGains())) {
            throw new BadRequestException("Income and salary fields cannot be negative");
        }
        // Validate negative deduction amounts
        if (isNegative(request.getSection80C()) || isNegative(request.getSection80CCD1B()) ||
                isNegative(request.getSection80D()) || isNegative(request.getSection80DParents()) ||
                isNegative(request.getSection80E()) || isNegative(request.getSection80G()) ||
                isNegative(request.getSection80TTA()) || isNegative(request.getHomeLoanInterest24B())) {
            throw new BadRequestException("Deduction fields cannot be negative");
        }
    }

    private boolean isNegative(BigDecimal val) {
        return val != null && val.compareTo(BigDecimal.ZERO) < 0;
    }

    private CalculationInput buildEngineInput(TaxCalculationRequest req) {
        FinancialYearEnum fyEnum = FinancialYearEnum.fromCode(req.getFinancialYear());
        TaxRegimeEnum regimeEnum = (req.getRegime() == RegimeType.NEW_REGIME) ? TaxRegimeEnum.NEW_REGIME : TaxRegimeEnum.OLD_REGIME;

        return CalculationInput.builder()
                .financialYear(fyEnum)
                .regime(regimeEnum)
                .ageCategory(req.getAgeCategory() != null ? req.getAgeCategory() : AgeCategory.GENERAL)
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
                .build();
    }

    private void populateCalculationDetails(TaxCalculation calc, EngineTaxResult result) {
        int order = 1;

        if (result.getStandardDeduction().compareTo(BigDecimal.ZERO) > 0) {
            calc.addDetail(createDetail("STANDARD_DEDUCTION", "Standard Deduction on Salary", result.getStandardDeduction(), order++));
        }
        if (result.getTotalExemptions().compareTo(BigDecimal.ZERO) > 0) {
            calc.addDetail(createDetail("HRA_EXEMPTION", "Section 10(13A) HRA Exemption", result.getTotalExemptions(), order++));
        }
        if (result.getTotalDeductions().compareTo(BigDecimal.ZERO) > 0) {
            calc.addDetail(createDetail("TOTAL_CHAPTER_VIA", "Total Deductions (Chapter VI-A)", result.getTotalDeductions(), order++));
        }

        // Slab breakdown line items
        for (CalculationBreakdown slab : result.getSlabBreakdowns()) {
            String desc = String.format("Tax on %s @ %s%%", slab.getSlabRange(), slab.getRatePercentage());
            calc.addDetail(createDetail("SLAB_TAX", desc, slab.getTaxInSlab(), order++));
        }

        if (result.getRebate87A().compareTo(BigDecimal.ZERO) > 0) {
            calc.addDetail(createDetail("REBATE_87A", "Section 87A Tax Rebate", result.getRebate87A().negate(), order++));
        }
        if (result.getSurcharge().compareTo(BigDecimal.ZERO) > 0) {
            calc.addDetail(createDetail("SURCHARGE", "High-Income Surcharge", result.getSurcharge(), order++));
        }
        if (result.getHealthAndEducationCess().compareTo(BigDecimal.ZERO) > 0) {
            calc.addDetail(createDetail("HEALTH_EDU_CESS", "Health & Education Cess (4%)", result.getHealthAndEducationCess(), order++));
        }

        calc.addDetail(createDetail("TOTAL_TAX_PAYABLE", "Total Tax Payable (Sec 288B Rounded)", result.getTotalTaxPayable(), order));
    }

    private TaxCalculationDetail createDetail(String compCode, String desc, BigDecimal amount, int order) {
        TaxComponent comp = taxComponentRepository.findByComponentCode(compCode)
                .orElseGet(() -> taxComponentRepository.save(TaxComponent.builder()
                        .componentCode(compCode)
                        .componentName(desc)
                        .componentType(TaxComponentType.OTHER)
                        .build()));

        return TaxCalculationDetail.builder()
                .taxComponent(comp)
                .itemDescription(desc)
                .amount(amount)
                .orderIndex(order)
                .build();
    }

    private TaxCalculationResult mapToCalculationResult(
            TaxCalculationRequest req, FinancialYear fy, TaxRegime regime,
            EngineTaxResult engineResult, TaxCalculation savedCalc) {

        List<TaxCalculationResult.DeductionItemDTO> deductions = engineResult.getDeductionBreakdowns().stream()
                .map(d -> TaxCalculationResult.DeductionItemDTO.builder()
                        .sectionCode(d.getSectionCode())
                        .sectionName(d.getSectionName())
                        .declaredAmount(d.getDeclaredAmount())
                        .allowedAmount(d.getEligibleAmount())
                        .statutoryCap(d.getStatutoryCap())
                        .build())
                .collect(Collectors.toList());

        List<TaxCalculationResult.SlabCalculationItemDTO> slabs = engineResult.getSlabBreakdowns().stream()
                .map(s -> TaxCalculationResult.SlabCalculationItemDTO.builder()
                        .slabRange(s.getSlabRange())
                        .ratePercentage(s.getRatePercentage())
                        .taxableAmountInSlab(s.getTaxableAmountInSlab())
                        .taxInSlab(s.getTaxInSlab())
                        .build())
                .collect(Collectors.toList());

        TaxCalculationResult.IncomeBreakdownDTO incomeBreakdown = TaxCalculationResult.IncomeBreakdownDTO.builder()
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
                .build();

        TaxCalculationResult.ApplicableTaxComponentsDTO components = TaxCalculationResult.ApplicableTaxComponentsDTO.builder()
                .standardDeduction(engineResult.getStandardDeduction())
                .rebate87A(engineResult.getRebate87A())
                .marginalRelief87A(engineResult.getMarginalRelief())
                .surcharge(engineResult.getSurcharge())
                .surchargeMarginalRelief(BigDecimal.ZERO)
                .healthAndEducationCess(engineResult.getHealthAndEducationCess())
                .build();

        return TaxCalculationResult.builder()
                .calculationId(savedCalc != null ? savedCalc.getId() : null)
                .uuid(savedCalc != null ? savedCalc.getUuid() : UUID.randomUUID().toString())
                .financialYear(fy.getYearCode())
                .assessmentYear(fy.getAssessmentYear())
                .selectedRegime(regime.getRegimeCode())
                .ageCategory(req.getAgeCategory() != null ? req.getAgeCategory() : AgeCategory.GENERAL)
                .totalIncome(engineResult.getGrossIncome())
                .incomeBreakdown(incomeBreakdown)
                .standardDeduction(engineResult.getStandardDeduction())
                .totalExemptions(engineResult.getTotalExemptions())
                .totalDeductions(engineResult.getTotalDeductions())
                .allowedDeductions(engineResult.getTotalDeductions())
                .deductionsBreakdown(deductions)
                .taxableIncome(engineResult.getNetTaxableIncome())
                .taxBeforeApplicableComponents(engineResult.getGrossTaxBeforeRebate())
                .slabWiseCalculation(slabs)
                .applicableComponents(components)
                .finalEstimatedLiability(engineResult.getTotalTaxPayable())
                .effectiveTaxRate(engineResult.getEffectiveTaxRatePercentage())
                .calculationTimestamp(savedCalc != null ? savedCalc.getCreatedAt() : LocalDateTime.now())
                .calculationAuditNotes(engineResult.getCalculationAuditNotes())
                .build();
    }

    private TaxCalculationResult mapEntityToResult(TaxCalculation calc) {
        TaxCalculationResult.ApplicableTaxComponentsDTO components = TaxCalculationResult.ApplicableTaxComponentsDTO.builder()
                .standardDeduction(calc.getStandardDeduction())
                .rebate87A(calc.getRebate87A())
                .marginalRelief87A(BigDecimal.ZERO)
                .surcharge(calc.getSurcharge())
                .healthAndEducationCess(calc.getCess())
                .build();

        List<TaxCalculationResult.SlabCalculationItemDTO> slabItems = calc.getCalculationDetails().stream()
                .filter(d -> d.getTaxComponent() != null && "SLAB_TAX".equals(d.getTaxComponent().getComponentCode()))
                .map(d -> TaxCalculationResult.SlabCalculationItemDTO.builder()
                        .slabRange(d.getItemDescription())
                        .ratePercentage(BigDecimal.ZERO)
                        .taxableAmountInSlab(BigDecimal.ZERO)
                        .taxInSlab(d.getAmount())
                        .build())
                .collect(Collectors.toList());

        return TaxCalculationResult.builder()
                .calculationId(calc.getId())
                .uuid(calc.getUuid())
                .financialYear(calc.getFinancialYear().getYearCode())
                .assessmentYear(calc.getFinancialYear().getAssessmentYear())
                .selectedRegime(calc.getTaxRegime().getRegimeCode())
                .ageCategory(AgeCategory.GENERAL)
                .totalIncome(calc.getGrossIncome())
                .standardDeduction(calc.getStandardDeduction())
                .totalExemptions(calc.getTotalExemptions())
                .totalDeductions(calc.getTotalDeductions())
                .allowedDeductions(calc.getTotalDeductions())
                .taxableIncome(calc.getNetTaxableIncome())
                .taxBeforeApplicableComponents(calc.getGrossTax())
                .slabWiseCalculation(slabItems)
                .applicableComponents(components)
                .finalEstimatedLiability(calc.getTotalTaxPayable())
                .effectiveTaxRate(calc.getEffectiveTaxRate())
                .calculationTimestamp(calc.getCreatedAt())
                .build();
    }

    @Override
    @Transactional
    public void deleteCalculation(Long id, UserPrincipal principal) {
        TaxCalculation calc = taxCalculationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Calculation not found with id: " + id));

        ownershipGuard.verifyUserOwnership(calc.getUser().getId(), principal);
        taxCalculationRepository.delete(calc);
    }
}

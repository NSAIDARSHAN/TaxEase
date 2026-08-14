package com.taxease.service.impl;

import com.taxease.dto.request.CreateDeductionRequest;
import com.taxease.dto.request.UpdateDeductionRequest;
import com.taxease.dto.response.CategoryDeductionSummary;
import com.taxease.dto.response.DeductionCategoryResponse;
import com.taxease.dto.response.DeductionResponse;
import com.taxease.dto.response.DeductionSummaryResponse;
import com.taxease.entity.*;
import com.taxease.entity.enums.DeductionStatus;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.DeductionEligibilityService;
import com.taxease.service.DeductionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Production implementation of DeductionService with statutory cap enforcement.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DeductionServiceImpl implements DeductionService {

    private final DeductionRepository deductionRepository;
    private final DeductionCategoryRepository deductionCategoryRepository;
    private final FinancialYearRepository financialYearRepository;
    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DeductionEligibilityService eligibilityService;
    private final ResourceOwnershipGuard ownershipGuard;

    @Override
    @Transactional
    public DeductionResponse createDeduction(CreateDeductionRequest request, UserPrincipal principal) {
        log.info("Creating deduction entry for user: {}, investment: {}", principal.getEmail(), request.getInvestmentName());

        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        DeductionCategory category = deductionCategoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Deduction category not found with id: " + request.getCategoryId()));

        Document document = null;
        if (request.getProofDocumentId() != null) {
            document = documentRepository.findById(request.getProofDocumentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + request.getProofDocumentId()));
            ownershipGuard.verifyOwnership(document.getUser().getId(), principal);
        }

        BigDecimal declared = request.getDeclaredAmount() != null ? request.getDeclaredAmount() : BigDecimal.ZERO;

        // Fetch existing deductions for this user and FY to compute cumulative statutory eligibility
        List<Deduction> existingDeductions = deductionRepository.findByUserAndFinancialYear(user, fy);
        BigDecimal existingEligibleSum = existingDeductions.stream()
                .filter(d -> d.getDeductionCategory() != null && d.getDeductionCategory().getSectionCode().equals(category.getSectionCode()))
                .map(d -> d.getEligibleAmount() != null ? d.getEligibleAmount() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal eligible = eligibilityService.calculateEligibleAmount(category.getSectionCode(), declared, fy, existingEligibleSum);

        Deduction deduction = Deduction.builder()
                .user(user)
                .financialYear(fy)
                .deductionCategory(category)
                .investmentName(request.getInvestmentName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .investmentDate(request.getInvestmentDate())
                .declaredAmount(declared)
                .verifiedAmount(document != null ? declared : null)
                .eligibleAmount(eligible)
                .status(document != null ? DeductionStatus.VERIFIED : DeductionStatus.DECLARED)
                .proofDocument(document)
                .notes(request.getNotes())
                .build();

        Deduction savedDeduction = deductionRepository.save(deduction);
        return mapToDeductionResponse(savedDeduction);
    }

    @Override
    @Transactional(readOnly = true)
    public DeductionResponse getDeductionById(Long id, UserPrincipal principal) {
        Deduction deduction = deductionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction record not found with id: " + id));

        ownershipGuard.verifyOwnership(deduction.getUser().getId(), principal);
        return mapToDeductionResponse(deduction);
    }

    @Override
    @Transactional
    public DeductionResponse updateDeduction(Long id, UpdateDeductionRequest request, UserPrincipal principal) {
        Deduction deduction = deductionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction record not found with id: " + id));

        ownershipGuard.verifyOwnership(deduction.getUser().getId(), principal);

        if (request.getCategoryId() != null) {
            DeductionCategory category = deductionCategoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Deduction category not found with id: " + request.getCategoryId()));
            deduction.setDeductionCategory(category);
        }

        if (request.getInvestmentName() != null && !request.getInvestmentName().isBlank()) {
            deduction.setInvestmentName(request.getInvestmentName().trim());
        }
        if (request.getDescription() != null) {
            deduction.setDescription(request.getDescription().trim());
        }
        if (request.getInvestmentDate() != null) {
            deduction.setInvestmentDate(request.getInvestmentDate());
        }
        if (request.getDeclaredAmount() != null) {
            deduction.setDeclaredAmount(request.getDeclaredAmount());
        }
        if (request.getStatus() != null) {
            deduction.setStatus(request.getStatus());
        }
        if (request.getNotes() != null) {
            deduction.setNotes(request.getNotes());
        }

        if (request.getProofDocumentId() != null) {
            Document document = documentRepository.findById(request.getProofDocumentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + request.getProofDocumentId()));
            ownershipGuard.verifyOwnership(document.getUser().getId(), principal);
            deduction.setProofDocument(document);
            deduction.setVerifiedAmount(deduction.getDeclaredAmount());
        }

        // Recalculate eligibility for all deductions in this FY to maintain accurate progressive bounds
        List<Deduction> allDeductions = deductionRepository.findByUserAndFinancialYear(deduction.getUser(), deduction.getFinancialYear());
        eligibilityService.recalculateAllEligibilities(allDeductions, deduction.getFinancialYear());
        deductionRepository.saveAll(allDeductions);

        Deduction updated = deductionRepository.findById(id).orElse(deduction);
        return mapToDeductionResponse(updated);
    }

    @Override
    @Transactional
    public void deleteDeduction(Long id, UserPrincipal principal) {
        Deduction deduction = deductionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Deduction record not found with id: " + id));

        ownershipGuard.verifyOwnership(deduction.getUser().getId(), principal);
        FinancialYear fy = deduction.getFinancialYear();
        User user = deduction.getUser();

        deductionRepository.delete(deduction);

        // Recalculate remaining items
        List<Deduction> remaining = deductionRepository.findByUserAndFinancialYear(user, fy);
        eligibilityService.recalculateAllEligibilities(remaining, fy);
        deductionRepository.saveAll(remaining);

        log.info("Deduction record {} deleted for user {}", id, principal.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeductionResponse> getUserDeductions(String financialYear, Long categoryId, DeductionStatus status, String search, String sortBy, String direction, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        List<Deduction> deductions = deductionRepository.findByUser(user);

        // Filter by financial year
        if (financialYear != null && !financialYear.isBlank()) {
            deductions = deductions.stream()
                    .filter(d -> d.getFinancialYear() != null && d.getFinancialYear().getYearCode().equalsIgnoreCase(financialYear.trim()))
                    .collect(Collectors.toList());
        }

        // Filter by category
        if (categoryId != null) {
            deductions = deductions.stream()
                    .filter(d -> d.getDeductionCategory() != null && d.getDeductionCategory().getId().equals(categoryId))
                    .collect(Collectors.toList());
        }

        // Filter by status
        if (status != null) {
            deductions = deductions.stream()
                    .filter(d -> d.getStatus() == status)
                    .collect(Collectors.toList());
        }

        // Search
        if (search != null && !search.isBlank()) {
            String query = search.toLowerCase().trim();
            deductions = deductions.stream()
                    .filter(d -> (d.getInvestmentName() != null && d.getInvestmentName().toLowerCase().contains(query))
                            || (d.getDescription() != null && d.getDescription().toLowerCase().contains(query)))
                    .collect(Collectors.toList());
        }

        // Sorting
        Comparator<Deduction> comparator = Comparator.comparing(Deduction::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        if ("declaredAmount".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Deduction::getDeclaredAmount, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("eligibleAmount".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Deduction::getEligibleAmount, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("investmentDate".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Deduction::getInvestmentDate, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("investmentName".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Deduction::getInvestmentName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
        }

        if ("DESC".equalsIgnoreCase(direction)) {
            comparator = comparator.reversed();
        }

        return deductions.stream()
                .sorted(comparator)
                .map(this::mapToDeductionResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DeductionSummaryResponse getDeductionSummary(String financialYear, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        FinancialYear fy = financialYearRepository.findByYearCode(financialYear)
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));

        List<Deduction> deductions = deductionRepository.findByUserAndFinancialYear(user, fy);

        // Ensure statutory eligibility is freshly recalculated
        eligibilityService.recalculateAllEligibilities(deductions, fy);

        BigDecimal totalDeclared = BigDecimal.ZERO;
        BigDecimal totalEligible = BigDecimal.ZERO;

        Map<String, DeductionAccumulator> sectionMap = new LinkedHashMap<>();

        for (Deduction d : deductions) {
            BigDecimal declared = d.getDeclaredAmount() != null ? d.getDeclaredAmount() : BigDecimal.ZERO;
            BigDecimal eligible = d.getEligibleAmount() != null ? d.getEligibleAmount() : BigDecimal.ZERO;

            totalDeclared = totalDeclared.add(declared);
            totalEligible = totalEligible.add(eligible);

            DeductionCategory cat = d.getDeductionCategory();
            String code = cat != null ? cat.getSectionCode() : "OTHER";
            String name = cat != null ? cat.getSectionName() : "Other Deductions";
            BigDecimal cap = cat != null ? cat.getMaxLimit() : null;

            DeductionAccumulator acc = sectionMap.computeIfAbsent(code, k -> new DeductionAccumulator(code, name, cap, cat != null ? cat.getApplicableRegime() : null));
            acc.declared = acc.declared.add(declared);
            acc.eligible = acc.eligible.add(eligible);
            acc.count++;
        }

        BigDecimal totalDisallowed = totalDeclared.subtract(totalEligible).max(BigDecimal.ZERO);

        List<CategoryDeductionSummary> summaries = new ArrayList<>();
        for (DeductionAccumulator acc : sectionMap.values()) {
            BigDecimal disallowed = acc.declared.subtract(acc.eligible).max(BigDecimal.ZERO);
            summaries.add(CategoryDeductionSummary.builder()
                    .sectionCode(acc.code)
                    .sectionName(acc.name)
                    .declaredAmount(acc.declared)
                    .eligibleAmount(acc.eligible)
                    .disallowedAmount(disallowed)
                    .statutoryCap(acc.cap)
                    .applicableRegime(acc.regime)
                    .entriesCount(acc.count)
                    .build());
        }

        return DeductionSummaryResponse.builder()
                .financialYear(fy.getYearCode())
                .totalDeclaredAmount(totalDeclared)
                .totalEligibleAmount(totalEligible)
                .totalDisallowedAmount(totalDisallowed)
                .totalDeductionEntries(deductions.size())
                .sectionSummaries(summaries)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DeductionCategoryResponse> getAllDeductionCategories() {
        return deductionCategoryRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(cat -> DeductionCategoryResponse.builder()
                        .id(cat.getId())
                        .sectionCode(cat.getSectionCode())
                        .sectionName(cat.getSectionName())
                        .description(cat.getDescription())
                        .maxLimit(cat.getMaxLimit())
                        .applicableRegime(cat.getApplicableRegime())
                        .displayOrder(cat.getDisplayOrder())
                        .build())
                .collect(Collectors.toList());
    }

    private DeductionResponse mapToDeductionResponse(Deduction deduction) {
        DeductionCategory cat = deduction.getDeductionCategory();
        Document doc = deduction.getProofDocument();

        return DeductionResponse.builder()
                .id(deduction.getId())
                .userId(deduction.getUser().getId())
                .financialYear(deduction.getFinancialYear() != null ? deduction.getFinancialYear().getYearCode() : null)
                .categoryId(cat != null ? cat.getId() : null)
                .sectionCode(cat != null ? cat.getSectionCode() : null)
                .sectionName(cat != null ? cat.getSectionName() : null)
                .statutoryCap(cat != null ? cat.getMaxLimit() : null)
                .applicableRegime(cat != null ? cat.getApplicableRegime() : null)
                .investmentName(deduction.getInvestmentName())
                .description(deduction.getDescription())
                .investmentDate(deduction.getInvestmentDate())
                .declaredAmount(deduction.getDeclaredAmount())
                .verifiedAmount(deduction.getVerifiedAmount())
                .eligibleAmount(deduction.getEligibleAmount())
                .status(deduction.getStatus())
                .proofDocumentId(doc != null ? doc.getId() : null)
                .proofDocumentName(doc != null ? doc.getOriginalFileName() : null)
                .notes(deduction.getNotes())
                .createdAt(deduction.getCreatedAt())
                .updatedAt(deduction.getUpdatedAt())
                .build();
    }

    private static class DeductionAccumulator {
        String code;
        String name;
        BigDecimal cap;
        com.taxease.entity.enums.ApplicableRegime regime;
        BigDecimal declared = BigDecimal.ZERO;
        BigDecimal eligible = BigDecimal.ZERO;
        long count = 0;

        DeductionAccumulator(String code, String name, BigDecimal cap, com.taxease.entity.enums.ApplicableRegime regime) {
            this.code = code;
            this.name = name;
            this.cap = cap;
            this.regime = regime;
        }
    }
}

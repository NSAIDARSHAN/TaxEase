package com.taxease.service.impl;

import com.taxease.dto.request.CreateIncomeRequest;
import com.taxease.dto.request.UpdateIncomeRequest;
import com.taxease.dto.response.CategoryIncomeSummary;
import com.taxease.dto.response.IncomeCategoryResponse;
import com.taxease.dto.response.IncomeResponse;
import com.taxease.dto.response.IncomeSummaryResponse;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.Income;
import com.taxease.entity.IncomeCategory;
import com.taxease.entity.User;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.FinancialYearRepository;
import com.taxease.repository.IncomeCategoryRepository;
import com.taxease.repository.IncomeRepository;
import com.taxease.repository.UserRepository;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.IncomeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Production implementation of IncomeService.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IncomeServiceImpl implements IncomeService {

    private final IncomeRepository incomeRepository;
    private final IncomeCategoryRepository incomeCategoryRepository;
    private final FinancialYearRepository financialYearRepository;
    private final UserRepository userRepository;
    private final ResourceOwnershipGuard ownershipGuard;

    @Override
    @Transactional
    public IncomeResponse createIncome(CreateIncomeRequest request, UserPrincipal principal) {
        log.info("Creating income entry for user: {}, source: {}", principal.getEmail(), request.getSourceName());

        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        IncomeCategory category = incomeCategoryRepository.findById(request.getCategoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Income category not found with id: " + request.getCategoryId()));

        BigDecimal gross = request.getGrossAmount() != null ? request.getGrossAmount() : BigDecimal.ZERO;
        BigDecimal exempt = request.getExemptAmount() != null ? request.getExemptAmount() : BigDecimal.ZERO;
        BigDecimal taxable = gross.subtract(exempt.min(gross));

        Income income = Income.builder()
                .user(user)
                .financialYear(fy)
                .incomeCategory(category)
                .sourceName(request.getSourceName().trim())
                .description(request.getDescription() != null ? request.getDescription().trim() : null)
                .incomeDate(request.getIncomeDate())
                .grossAmount(gross)
                .exemptAmount(exempt)
                .taxableAmount(taxable)
                .notes(request.getNotes())
                .build();

        Income savedIncome = incomeRepository.save(income);
        return mapToIncomeResponse(savedIncome);
    }

    @Override
    @Transactional(readOnly = true)
    public IncomeResponse getIncomeById(Long id, UserPrincipal principal) {
        Income income = incomeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found with id: " + id));

        ownershipGuard.verifyOwnership(income.getUser().getId(), principal);
        return mapToIncomeResponse(income);
    }

    @Override
    @Transactional
    public IncomeResponse updateIncome(Long id, UpdateIncomeRequest request, UserPrincipal principal) {
        Income income = incomeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found with id: " + id));

        ownershipGuard.verifyOwnership(income.getUser().getId(), principal);

        if (request.getCategoryId() != null) {
            IncomeCategory category = incomeCategoryRepository.findById(request.getCategoryId())
                    .orElseThrow(() -> new ResourceNotFoundException("Income category not found with id: " + request.getCategoryId()));
            income.setIncomeCategory(category);
        }

        if (request.getSourceName() != null && !request.getSourceName().isBlank()) {
            income.setSourceName(request.getSourceName().trim());
        }
        if (request.getDescription() != null) {
            income.setDescription(request.getDescription().trim());
        }
        if (request.getIncomeDate() != null) {
            income.setIncomeDate(request.getIncomeDate());
        }
        if (request.getGrossAmount() != null) {
            income.setGrossAmount(request.getGrossAmount());
        }
        if (request.getExemptAmount() != null) {
            income.setExemptAmount(request.getExemptAmount());
        }
        if (request.getNotes() != null) {
            income.setNotes(request.getNotes());
        }

        BigDecimal gross = income.getGrossAmount() != null ? income.getGrossAmount() : BigDecimal.ZERO;
        BigDecimal exempt = income.getExemptAmount() != null ? income.getExemptAmount() : BigDecimal.ZERO;
        income.setTaxableAmount(gross.subtract(exempt.min(gross)));

        Income updated = incomeRepository.save(income);
        return mapToIncomeResponse(updated);
    }

    @Override
    @Transactional
    public void deleteIncome(Long id, UserPrincipal principal) {
        Income income = incomeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Income record not found with id: " + id));

        ownershipGuard.verifyOwnership(income.getUser().getId(), principal);
        incomeRepository.delete(income);
        log.info("Income record {} deleted for user {}", id, principal.getEmail());
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncomeResponse> getUserIncomes(String financialYear, Long categoryId, String search, String sortBy, String direction, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        List<Income> incomes = incomeRepository.findByUser(user);

        // Filter by financial year
        if (financialYear != null && !financialYear.isBlank()) {
            incomes = incomes.stream()
                    .filter(inc -> inc.getFinancialYear() != null && inc.getFinancialYear().getYearCode().equalsIgnoreCase(financialYear.trim()))
                    .collect(Collectors.toList());
        }

        // Filter by category ID
        if (categoryId != null) {
            incomes = incomes.stream()
                    .filter(inc -> inc.getIncomeCategory() != null && inc.getIncomeCategory().getId().equals(categoryId))
                    .collect(Collectors.toList());
        }

        // Search in sourceName or description
        if (search != null && !search.isBlank()) {
            String query = search.toLowerCase().trim();
            incomes = incomes.stream()
                    .filter(inc -> (inc.getSourceName() != null && inc.getSourceName().toLowerCase().contains(query))
                            || (inc.getDescription() != null && inc.getDescription().toLowerCase().contains(query)))
                    .collect(Collectors.toList());
        }

        // Sorting
        Comparator<Income> comparator = Comparator.comparing(Income::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        if ("grossAmount".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Income::getGrossAmount, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("incomeDate".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Income::getIncomeDate, Comparator.nullsLast(Comparator.naturalOrder()));
        } else if ("sourceName".equalsIgnoreCase(sortBy)) {
            comparator = Comparator.comparing(Income::getSourceName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
        }

        if ("DESC".equalsIgnoreCase(direction)) {
            comparator = comparator.reversed();
        }

        return incomes.stream()
                .sorted(comparator)
                .map(this::mapToIncomeResponse)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public IncomeSummaryResponse getIncomeSummary(String financialYear, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + principal.getId()));

        FinancialYear fy = financialYearRepository.findByYearCode(financialYear)
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));

        List<Income> incomes = incomeRepository.findByUserAndFinancialYear(user, fy);

        BigDecimal totalGross = BigDecimal.ZERO;
        BigDecimal totalExempt = BigDecimal.ZERO;
        BigDecimal totalTaxable = BigDecimal.ZERO;

        Map<String, CategoryAccumulator> categoryMap = new LinkedHashMap<>();

        for (Income inc : incomes) {
            BigDecimal gross = inc.getGrossAmount() != null ? inc.getGrossAmount() : BigDecimal.ZERO;
            BigDecimal exempt = inc.getExemptAmount() != null ? inc.getExemptAmount() : BigDecimal.ZERO;
            BigDecimal taxable = inc.getTaxableAmount() != null ? inc.getTaxableAmount() : BigDecimal.ZERO;

            totalGross = totalGross.add(gross);
            totalExempt = totalExempt.add(exempt);
            totalTaxable = totalTaxable.add(taxable);

            String catCode = inc.getIncomeCategory() != null ? inc.getIncomeCategory().getCategoryCode() : "OTHER";
            String catName = inc.getIncomeCategory() != null ? inc.getIncomeCategory().getCategoryName() : "Other Income";

            CategoryAccumulator acc = categoryMap.computeIfAbsent(catCode, k -> new CategoryAccumulator(catCode, catName));
            acc.gross = acc.gross.add(gross);
            acc.exempt = acc.exempt.add(exempt);
            acc.taxable = acc.taxable.add(taxable);
            acc.count++;
        }

        List<CategoryIncomeSummary> summaries = new ArrayList<>();
        for (CategoryAccumulator acc : categoryMap.values()) {
            BigDecimal percentage = BigDecimal.ZERO;
            if (totalGross.compareTo(BigDecimal.ZERO) > 0) {
                percentage = acc.gross.multiply(new BigDecimal("100")).divide(totalGross, 2, RoundingMode.HALF_UP);
            }

            summaries.add(CategoryIncomeSummary.builder()
                    .categoryCode(acc.code)
                    .categoryName(acc.name)
                    .grossAmount(acc.gross)
                    .exemptAmount(acc.exempt)
                    .taxableAmount(acc.taxable)
                    .percentageOfTotal(percentage)
                    .entriesCount(acc.count)
                    .build());
        }

        return IncomeSummaryResponse.builder()
                .financialYear(fy.getYearCode())
                .assessmentYear(fy.getAssessmentYear())
                .totalGrossIncome(totalGross)
                .totalExemptIncome(totalExempt)
                .totalTaxableIncome(totalTaxable)
                .totalIncomeEntries(incomes.size())
                .categorySummaries(summaries)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<IncomeCategoryResponse> getAllIncomeCategories() {
        return incomeCategoryRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(cat -> IncomeCategoryResponse.builder()
                        .id(cat.getId())
                        .categoryCode(cat.getCategoryCode())
                        .categoryName(cat.getCategoryName())
                        .description(cat.getDescription())
                        .isTaxable(cat.isTaxable())
                        .displayOrder(cat.getDisplayOrder())
                        .build())
                .collect(Collectors.toList());
    }

    private IncomeResponse mapToIncomeResponse(Income income) {
        return IncomeResponse.builder()
                .id(income.getId())
                .userId(income.getUser().getId())
                .financialYear(income.getFinancialYear() != null ? income.getFinancialYear().getYearCode() : null)
                .categoryId(income.getIncomeCategory() != null ? income.getIncomeCategory().getId() : null)
                .categoryCode(income.getIncomeCategory() != null ? income.getIncomeCategory().getCategoryCode() : null)
                .categoryName(income.getIncomeCategory() != null ? income.getIncomeCategory().getCategoryName() : null)
                .sourceName(income.getSourceName())
                .description(income.getDescription())
                .incomeDate(income.getIncomeDate())
                .grossAmount(income.getGrossAmount())
                .exemptAmount(income.getExemptAmount())
                .taxableAmount(income.getTaxableAmount())
                .notes(income.getNotes())
                .createdAt(income.getCreatedAt())
                .updatedAt(income.getUpdatedAt())
                .build();
    }

    private static class CategoryAccumulator {
        String code;
        String name;
        BigDecimal gross = BigDecimal.ZERO;
        BigDecimal exempt = BigDecimal.ZERO;
        BigDecimal taxable = BigDecimal.ZERO;
        long count = 0;

        CategoryAccumulator(String code, String name) {
            this.code = code;
            this.name = name;
        }
    }
}

package com.taxease.config;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.entity.*;
import com.taxease.entity.enums.*;
import com.taxease.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Database Seeder for initializing master tax definitions and clearly marked DEMO users in development.
 */
@Component
@Profile({"dev", "default"})
@RequiredArgsConstructor
@Slf4j
public class DatabaseSeeder implements CommandLineRunner {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final UserProfileRepository userProfileRepository;
    private final FinancialYearRepository financialYearRepository;
    private final TaxRegimeRepository taxRegimeRepository;
    private final IncomeCategoryRepository incomeCategoryRepository;
    private final DeductionCategoryRepository deductionCategoryRepository;
    private final TaxComponentRepository taxComponentRepository;
    private final TaxSlabRepository taxSlabRepository;
    private final TaxRuleRepository taxRuleRepository;
    private final DeductionRuleRepository deductionRuleRepository;

    @Override
    @Transactional
    public void run(String... args) {
        log.info("Starting TaxEase database initialization and seed process...");

        // 1. Roles
        Role userRole = seedRole(RoleType.ROLE_USER, "Standard registered user with personal tax calculation access");
        Role adminRole = seedRole(RoleType.ROLE_ADMIN, "System administrator with tax rule and user management access");

        // 2. Financial Years
        FinancialYear fy2425 = seedFinancialYear("2024-25", "2025-26", LocalDate.of(2024, 4, 1), LocalDate.of(2025, 3, 31), true);
        FinancialYear fy2324 = seedFinancialYear("2023-24", "2024-25", LocalDate.of(2023, 4, 1), LocalDate.of(2024, 3, 31), false);
        FinancialYear fy2526 = seedFinancialYear("2025-26", "2026-27", LocalDate.of(2025, 4, 1), LocalDate.of(2026, 3, 31), false);

        // 3. Tax Regimes
        TaxRegime newRegime = seedTaxRegime(RegimeType.NEW_REGIME, "New Tax Regime (Section 115BAC)", "Default progressive slab system with reduced rates and standard deduction");
        TaxRegime oldRegime = seedTaxRegime(RegimeType.OLD_REGIME, "Old Tax Regime", "Traditional tax regime with full Chapter VI-A and Section 10 deductions");

        // 4. Income Categories
        seedIncomeCategories();

        // 5. Deduction Categories
        seedDeductionCategories();

        // 6. Tax Components
        seedTaxComponents();

        // 7. Tax Slabs (FY 2024-25 / FY 2023-24 / FY 2025-26)
        seedTaxSlabs(fy2425, newRegime, oldRegime);
        seedTaxSlabsFY2324(fy2324, newRegime, oldRegime);
        seedTaxSlabs(fy2526, newRegime, oldRegime);

        // 8. Tax Rules (FY 2024-25 / FY 2023-24)
        seedTaxRules(fy2425, newRegime, oldRegime);
        seedTaxRulesFY2324(fy2324, newRegime, oldRegime);
        seedTaxRules(fy2526, newRegime, oldRegime);

        // 9. Deduction Rules
        seedDeductionRules(fy2425, newRegime, oldRegime);
        seedDeductionRules(fy2324, newRegime, oldRegime);
        seedDeductionRules(fy2526, newRegime, oldRegime);

        // 10. Demo Users (Clearly identified for development)
        seedDemoUsers(userRole, adminRole);

        log.info("TaxEase database seeding completed successfully.");
    }

    private Role seedRole(RoleType roleType, String description) {
        return roleRepository.findByName(roleType).orElseGet(() -> {
            Role role = Role.builder()
                    .name(roleType)
                    .description(description)
                    .build();
            return roleRepository.save(role);
        });
    }

    private FinancialYear seedFinancialYear(String yearCode, String ay, LocalDate start, LocalDate end, boolean isCurrent) {
        return financialYearRepository.findByYearCode(yearCode).orElseGet(() -> {
            FinancialYear fy = FinancialYear.builder()
                    .yearCode(yearCode)
                    .assessmentYear(ay)
                    .startDate(start)
                    .endDate(end)
                    .isCurrent(isCurrent)
                    .isFilingActive(true)
                    .build();
            return financialYearRepository.save(fy);
        });
    }

    private TaxRegime seedTaxRegime(RegimeType code, String name, String desc) {
        return taxRegimeRepository.findByRegimeCode(code).orElseGet(() -> {
            TaxRegime regime = TaxRegime.builder()
                    .regimeCode(code)
                    .name(name)
                    .description(desc)
                    .isActive(true)
                    .build();
            return taxRegimeRepository.save(regime);
        });
    }

    private void seedIncomeCategories() {
        createIncomeCategoryIfAbsent("SALARY", "Salary Income", "Gross salary, allowances, and perquisites", 1);
        createIncomeCategoryIfAbsent("HOUSE_PROPERTY", "Income from House Property", "Rental income or interest loss on housing loan", 2);
        createIncomeCategoryIfAbsent("BUSINESS_PROFESSION", "Profits & Gains of Business / Profession", "Income from freelancing, consulting, or business", 3);
        createIncomeCategoryIfAbsent("CAPITAL_GAINS_STCG", "Short Term Capital Gains (STCG)", "Gains from equity (<1 yr) or other short-term assets", 4);
        createIncomeCategoryIfAbsent("CAPITAL_GAINS_LTCG", "Long Term Capital Gains (LTCG)", "Gains from equity (>1 yr) or real estate (>2 yrs)", 5);
        createIncomeCategoryIfAbsent("OTHER_SOURCES", "Income from Other Sources", "Savings account interest, fixed deposits, dividends", 6);
    }

    private void createIncomeCategoryIfAbsent(String code, String name, String desc, int order) {
        if (incomeCategoryRepository.findByCategoryCode(code).isEmpty()) {
            incomeCategoryRepository.save(IncomeCategory.builder()
                    .categoryCode(code)
                    .categoryName(name)
                    .description(desc)
                    .displayOrder(order)
                    .isTaxable(true)
                    .build());
        }
    }

    private void seedDeductionCategories() {
        createDeductionCategoryIfAbsent("SEC_80C", "Section 80C (PPF, EPF, ELSS, Life Insurance)", "Combined statutory deduction cap", new BigDecimal("150000.00"), ApplicableRegime.OLD_ONLY, 1);
        createDeductionCategoryIfAbsent("SEC_80CCD_1B", "Section 80CCD(1B) (National Pension Scheme - NPS)", "Additional exclusive NPS contribution", new BigDecimal("50000.00"), ApplicableRegime.BOTH, 2);
        createDeductionCategoryIfAbsent("SEC_80D_SELF", "Section 80D (Health Insurance - Self & Family)", "Mediclaim premium and preventive health checkup", new BigDecimal("25000.00"), ApplicableRegime.OLD_ONLY, 3);
        createDeductionCategoryIfAbsent("SEC_80D_PARENTS", "Section 80D (Health Insurance - Parents)", "Mediclaim for parents (up to 50k for senior citizens)", new BigDecimal("50000.00"), ApplicableRegime.OLD_ONLY, 4);
        createDeductionCategoryIfAbsent("SEC_24B", "Section 24(b) (Home Loan Interest)", "Interest on self-occupied housing loan", new BigDecimal("200000.00"), ApplicableRegime.OLD_ONLY, 5);
        createDeductionCategoryIfAbsent("SEC_80E", "Section 80E (Education Loan Interest)", "Higher education loan interest without limit", null, ApplicableRegime.OLD_ONLY, 6);
        createDeductionCategoryIfAbsent("SEC_80G", "Section 80G (Charitable Donations)", "Donations to eligible charitable relief funds", null, ApplicableRegime.OLD_ONLY, 7);
        createDeductionCategoryIfAbsent("SEC_80TTA", "Section 80TTA (Savings Account Interest)", "Savings bank interest for individuals < 60", new BigDecimal("10000.00"), ApplicableRegime.OLD_ONLY, 8);
        createDeductionCategoryIfAbsent("SEC_80TTB", "Section 80TTB (Senior Citizen Deposit Interest)", "Interest from bank deposits for senior citizens", new BigDecimal("50000.00"), ApplicableRegime.OLD_ONLY, 9);
    }

    private void createDeductionCategoryIfAbsent(String code, String name, String desc, BigDecimal cap, ApplicableRegime regime, int order) {
        if (deductionCategoryRepository.findBySectionCode(code).isEmpty()) {
            deductionCategoryRepository.save(DeductionCategory.builder()
                    .sectionCode(code)
                    .sectionName(name)
                    .description(desc)
                    .maxLimit(cap)
                    .applicableRegime(regime)
                    .displayOrder(order)
                    .build());
        }
    }

    private void seedTaxComponents() {
        createTaxComponentIfAbsent("GROSS_SALARY", "Gross Salary", TaxComponentType.INCOME, "Total gross earnings from employment");
        createTaxComponentIfAbsent("STANDARD_DEDUCTION", "Standard Deduction", TaxComponentType.STANDARD_DEDUCTION, "Statutory salary deduction");
        createTaxComponentIfAbsent("HRA_EXEMPTION", "HRA Exemption", TaxComponentType.EXEMPTION, "Section 10(13A) House Rent Allowance exemption");
        createTaxComponentIfAbsent("TOTAL_CHAPTER_VIA", "Total Deductions (Chapter VI-A)", TaxComponentType.DEDUCTION, "Total eligible 80C, 80D, etc. deductions");
        createTaxComponentIfAbsent("NET_TAXABLE_INCOME", "Net Taxable Income", TaxComponentType.NET_TAXABLE_INCOME, "Taxable base after deductions");
        createTaxComponentIfAbsent("SLAB_TAX", "Tax on Total Income", TaxComponentType.TAX_SLAB, "Progressive slab calculation");
        createTaxComponentIfAbsent("REBATE_87A", "Section 87A Rebate", TaxComponentType.REBATE, "Tax rebate for eligible income brackets");
        createTaxComponentIfAbsent("SURCHARGE", "Surcharge", TaxComponentType.SURCHARGE, "Additional levy on high net-worth earners");
        createTaxComponentIfAbsent("MARGINAL_RELIEF", "Marginal Relief", TaxComponentType.MARGINAL_RELIEF, "Relief adjustment for marginal surcharge bounds");
        createTaxComponentIfAbsent("HEALTH_EDU_CESS", "Health & Education Cess (4%)", TaxComponentType.CESS, "Mandatory 4% cess on tax");
        createTaxComponentIfAbsent("TOTAL_TAX_PAYABLE", "Total Tax Payable", TaxComponentType.TOTAL_TAX_PAYABLE, "Final net tax liability");
    }

    private void createTaxComponentIfAbsent(String code, String name, TaxComponentType type, String desc) {
        if (taxComponentRepository.findByComponentCode(code).isEmpty()) {
            taxComponentRepository.save(TaxComponent.builder()
                    .componentCode(code)
                    .componentName(name)
                    .componentType(type)
                    .description(desc)
                    .build());
        }
    }

    private void seedTaxSlabs(FinancialYear fy, TaxRegime newRegime, TaxRegime oldRegime) {
        if (taxSlabRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(fy, newRegime).isEmpty()) {
            // New Regime Slabs (FY 2024-25 / FY 2025-26 as per Budget 2024)
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("0.00"), new BigDecimal("300000.00"), new BigDecimal("0.00"), 1));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("300000.01"), new BigDecimal("700000.00"), new BigDecimal("5.00"), 2));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("700000.01"), new BigDecimal("1000000.00"), new BigDecimal("10.00"), 3));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("1000000.01"), new BigDecimal("1200000.00"), new BigDecimal("15.00"), 4));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("1200000.01"), new BigDecimal("1500000.00"), new BigDecimal("20.00"), 5));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("1500000.01"), null, new BigDecimal("30.00"), 6));
        }

        if (taxSlabRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(fy, oldRegime).isEmpty()) {
            // Old Regime Slabs (General: Age < 60)
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("0.00"), new BigDecimal("250000.00"), new BigDecimal("0.00"), 1));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("250000.01"), new BigDecimal("500000.00"), new BigDecimal("5.00"), 2));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("500000.01"), new BigDecimal("1000000.00"), new BigDecimal("20.00"), 3));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("1000000.01"), null, new BigDecimal("30.00"), 4));

            // Old Regime Slabs (Senior: Age 60-80)
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SENIOR, new BigDecimal("0.00"), new BigDecimal("300000.00"), new BigDecimal("0.00"), 1));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SENIOR, new BigDecimal("300000.01"), new BigDecimal("500000.00"), new BigDecimal("5.00"), 2));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SENIOR, new BigDecimal("500000.01"), new BigDecimal("1000000.00"), new BigDecimal("20.00"), 3));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SENIOR, new BigDecimal("1000000.01"), null, new BigDecimal("30.00"), 4));

            // Old Regime Slabs (Super Senior: Age > 80)
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SUPER_SENIOR, new BigDecimal("0.00"), new BigDecimal("500000.00"), new BigDecimal("0.00"), 1));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SUPER_SENIOR, new BigDecimal("500000.01"), new BigDecimal("1000000.00"), new BigDecimal("20.00"), 2));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.SUPER_SENIOR, new BigDecimal("1000000.01"), null, new BigDecimal("30.00"), 3));
        }
    }

    private void seedTaxSlabsFY2324(FinancialYear fy, TaxRegime newRegime, TaxRegime oldRegime) {
        if (taxSlabRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(fy, newRegime).isEmpty()) {
            // New Regime Slabs (FY 2023-24: 0-3L 0%, 3-6L 5%, 6-9L 10%, 9-12L 15%, 12-15L 20%, >15L 30%)
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("0.00"), new BigDecimal("300000.00"), new BigDecimal("0.00"), 1));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("300000.01"), new BigDecimal("600000.00"), new BigDecimal("5.00"), 2));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("600000.01"), new BigDecimal("900000.00"), new BigDecimal("10.00"), 3));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("900000.01"), new BigDecimal("1200000.00"), new BigDecimal("15.00"), 4));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("1200000.01"), new BigDecimal("1500000.00"), new BigDecimal("20.00"), 5));
            taxSlabRepository.save(createSlab(fy, newRegime, AgeCategory.GENERAL, new BigDecimal("1500000.01"), null, new BigDecimal("30.00"), 6));
        }

        if (taxSlabRepository.findByFinancialYearAndTaxRegimeAndIsActiveTrueOrderByDisplayOrderAsc(fy, oldRegime).isEmpty()) {
            // Old Regime Slabs
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("0.00"), new BigDecimal("250000.00"), new BigDecimal("0.00"), 1));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("250000.01"), new BigDecimal("500000.00"), new BigDecimal("5.00"), 2));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("500000.01"), new BigDecimal("1000000.00"), new BigDecimal("20.00"), 3));
            taxSlabRepository.save(createSlab(fy, oldRegime, AgeCategory.GENERAL, new BigDecimal("1000000.01"), null, new BigDecimal("30.00"), 4));
        }
    }

    private TaxSlab createSlab(FinancialYear fy, TaxRegime regime, AgeCategory age, BigDecimal from, BigDecimal to, BigDecimal rate, int order) {
        return TaxSlab.builder()
                .financialYear(fy)
                .taxRegime(regime)
                .ageCategory(age)
                .fromAmount(from)
                .toAmount(to)
                .ratePercentage(rate)
                .displayOrder(order)
                .isActive(true)
                .build();
    }

    private void seedTaxRules(FinancialYear fy, TaxRegime newRegime, TaxRegime oldRegime) {
        createTaxRuleIfAbsent(fy, newRegime, "STANDARD_DEDUCTION_SALARY", new BigDecimal("75000.00"), "Standard deduction for salaried individuals under New Regime (Budget 2024)");
        createTaxRuleIfAbsent(fy, oldRegime, "STANDARD_DEDUCTION_SALARY", new BigDecimal("50000.00"), "Standard deduction for salaried individuals under Old Regime");
        createTaxRuleIfAbsent(fy, newRegime, "SEC_87A_INCOME_LIMIT", new BigDecimal("700000.00"), "Income threshold for 87A full rebate under New Regime");
        createTaxRuleIfAbsent(fy, newRegime, "SEC_87A_MAX_REBATE", new BigDecimal("25000.00"), "Max rebate amount under Sec 87A (New Regime)");
        createTaxRuleIfAbsent(fy, oldRegime, "SEC_87A_INCOME_LIMIT", new BigDecimal("500000.00"), "Income threshold for 87A rebate under Old Regime");
        createTaxRuleIfAbsent(fy, oldRegime, "SEC_87A_MAX_REBATE", new BigDecimal("12500.00"), "Max rebate amount under Sec 87A (Old Regime)");
        createTaxRuleIfAbsent(fy, null, "CESS_RATE_PERCENTAGE", new BigDecimal("4.00"), "Health & Education Cess percentage");
    }

    private void seedTaxRulesFY2324(FinancialYear fy, TaxRegime newRegime, TaxRegime oldRegime) {
        createTaxRuleIfAbsent(fy, newRegime, "STANDARD_DEDUCTION_SALARY", new BigDecimal("50000.00"), "Standard deduction under New Regime for FY 2023-24");
        createTaxRuleIfAbsent(fy, oldRegime, "STANDARD_DEDUCTION_SALARY", new BigDecimal("50000.00"), "Standard deduction under Old Regime for FY 2023-24");
        createTaxRuleIfAbsent(fy, newRegime, "SEC_87A_INCOME_LIMIT", new BigDecimal("700000.00"), "Income threshold for 87A full rebate under New Regime");
        createTaxRuleIfAbsent(fy, newRegime, "SEC_87A_MAX_REBATE", new BigDecimal("25000.00"), "Max rebate amount under Sec 87A (New Regime)");
        createTaxRuleIfAbsent(fy, oldRegime, "SEC_87A_INCOME_LIMIT", new BigDecimal("500000.00"), "Income threshold for 87A rebate under Old Regime");
        createTaxRuleIfAbsent(fy, oldRegime, "SEC_87A_MAX_REBATE", new BigDecimal("12500.00"), "Max rebate amount under Sec 87A (Old Regime)");
        createTaxRuleIfAbsent(fy, null, "CESS_RATE_PERCENTAGE", new BigDecimal("4.00"), "Health & Education Cess percentage");
    }

    private void createTaxRuleIfAbsent(FinancialYear fy, TaxRegime regime, String key, BigDecimal value, String desc) {
        if (taxRuleRepository.findByFinancialYearAndTaxRegimeAndRuleKeyAndIsActiveTrue(fy, regime, key).isEmpty()) {
            taxRuleRepository.save(TaxRule.builder()
                    .financialYear(fy)
                    .taxRegime(regime)
                    .ruleKey(key)
                    .ruleValue(value)
                    .description(desc)
                    .isActive(true)
                    .build());
        }
    }

    private void seedDeductionRules(FinancialYear fy, TaxRegime newRegime, TaxRegime oldRegime) {
        deductionCategoryRepository.findAll().forEach(cat -> {
            // Old Regime Deduction Rules
            createDeductionRuleIfAbsent(fy, oldRegime, cat, cat.getSectionCode(), cat.getMaxLimit(), true, cat.getDescription(), cat.getDisplayOrder());

            // New Regime Deduction Rules (Section 80CCD_1B and other general 80CCD(2) allowed, others disallowed)
            boolean allowedInNew = cat.getSectionCode().equals("SEC_80CCD_1B");
            createDeductionRuleIfAbsent(fy, newRegime, cat, cat.getSectionCode(), allowedInNew ? cat.getMaxLimit() : BigDecimal.ZERO, allowedInNew, cat.getDescription(), cat.getDisplayOrder());
        });
    }

    private void createDeductionRuleIfAbsent(FinancialYear fy, TaxRegime regime, DeductionCategory cat, String section, BigDecimal limit, boolean allowed, String desc, int order) {
        if (deductionRuleRepository.findByFinancialYearAndTaxRegimeAndSectionCodeAndIsActiveTrue(fy, regime, section).isEmpty()) {
            deductionRuleRepository.save(DeductionRule.builder()
                    .financialYear(fy)
                    .taxRegime(regime)
                    .deductionCategory(cat)
                    .sectionCode(section)
                    .maxLimit(limit)
                    .isAllowedInRegime(allowed)
                    .description(desc)
                    .displayOrder(order)
                    .isActive(true)
                    .build());
        }
    }

    private void seedDemoUsers(Role userRole, Role adminRole) {
        // DEMO USER (Identified clearly as sample development account)
        String demoUserEmail = "demo.user@taxease.com";
        if (userRepository.findByEmail(demoUserEmail).isEmpty()) {
            String encodedPassword = "$2a$12$e80yqM8gXz8.V4K3m3qI5.r6sK3F9wG6vJ3rV.l6w6iCg7eTzC2f6";
            User demoUser = User.builder()
                    .email(demoUserEmail)
                    .passwordHash(encodedPassword)
                    .fullName("Demo Taxpayer (Sample Account)")
                    .phoneNumber("9876543210")
                    .isActive(true)
                    .isVerified(true)
                    .build();
            User savedUser = userRepository.save(demoUser);

            userRoleRepository.save(UserRole.builder()
                    .user(savedUser)
                    .role(userRole)
                    .build());

            userProfileRepository.save(UserProfile.builder()
                    .user(savedUser)
                    .panNumber("ABCDE1234F")
                    .dateOfBirth(LocalDate.of(1995, 6, 15))
                    .ageCategory(AgeCategory.GENERAL)
                    .employmentType(EmploymentType.SALARIED)
                    .residentialStatus(ResidentialStatus.RESIDENT_INDIVIDUAL)
                    .city("Bengaluru")
                    .isMetroCity(true)
                    .address("100 Feet Road, Indiranagar")
                    .pincode("560038")
                    .build());

            log.info("Demo User created: email={}, credentials=DemoUser@123", demoUserEmail);
        }

        // DEMO ADMIN USER (Identified clearly as sample admin account)
        String demoAdminEmail = "admin.demo@taxease.com";
        if (userRepository.findByEmail(demoAdminEmail).isEmpty()) {
            String encodedAdminPassword = "$2a$12$e80yqM8gXz8.V4K3m3qI5.r6sK3F9wG6vJ3rV.l6w6iCg7eTzC2f6";
            User demoAdmin = User.builder()
                    .email(demoAdminEmail)
                    .passwordHash(encodedAdminPassword)
                    .fullName("System Administrator (Demo Admin)")
                    .phoneNumber("9876543211")
                    .isActive(true)
                    .isVerified(true)
                    .build();
            User savedAdmin = userRepository.save(demoAdmin);

            userRoleRepository.save(UserRole.builder()
                    .user(savedAdmin)
                    .role(adminRole)
                    .build());

            userRoleRepository.save(UserRole.builder()
                    .user(savedAdmin)
                    .role(userRole)
                    .build());

            log.info("Demo Admin created: email={}, credentials=DemoAdmin@123", demoAdminEmail);
        }
    }
}

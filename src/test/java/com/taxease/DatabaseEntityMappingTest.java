package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.entity.*;
import com.taxease.entity.enums.*;
import com.taxease.repository.*;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
class DatabaseEntityMappingTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRoleRepository userRoleRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Autowired
    private TaxRegimeRepository taxRegimeRepository;

    @Autowired
    private IncomeCategoryRepository incomeCategoryRepository;

    @Autowired
    private IncomeRepository incomeRepository;

    @Autowired
    private DeductionCategoryRepository deductionCategoryRepository;

    @Autowired
    private DeductionRepository deductionRepository;

    @Autowired
    private TaxSlabRepository taxSlabRepository;

    @Autowired
    private TaxRuleRepository taxRuleRepository;

    @Autowired
    private TaxComponentRepository taxComponentRepository;

    @Autowired
    private TaxCalculationRepository taxCalculationRepository;

    @Autowired
    private TaxCalculationDetailRepository taxCalculationDetailRepository;

    @Autowired
    private DocumentRepository documentRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AIConversationRepository aiConversationRepository;

    @Autowired
    private AIMessageRepository aiMessageRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    @DisplayName("Should persist and retrieve all 20 entities with proper foreign keys and cascade rules")
    void testAllEntitiesAndRelationshipsPersistence() {
        // 1. Role
        Role role = Role.builder()
                .name(RoleType.ROLE_USER)
                .description("Test User Role")
                .build();
        role = entityManager.persistFlushFind(role);
        assertThat(role.getId()).isNotNull();

        // 2. User
        User user = User.builder()
                .email("test.taxpayer@taxease.com")
                .passwordHash("$2a$12$securehash")
                .fullName("Test Taxpayer")
                .phoneNumber("9999999999")
                .isActive(true)
                .isVerified(true)
                .build();
        user = entityManager.persistFlushFind(user);
        assertThat(user.getId()).isNotNull();

        // 3. UserRole
        UserRole userRole = UserRole.builder()
                .user(user)
                .role(role)
                .build();
        userRole = entityManager.persistFlushFind(userRole);
        assertThat(userRole.getId()).isNotNull();

        // 4. UserProfile
        UserProfile profile = UserProfile.builder()
                .user(user)
                .panNumber("ABCDE1234F")
                .dateOfBirth(LocalDate.of(1990, 1, 1))
                .residentialStatus(ResidentialStatus.RESIDENT_INDIVIDUAL)
                .ageCategory(AgeCategory.GENERAL)
                .employmentType(EmploymentType.SALARIED)
                .city("Mumbai")
                .isMetroCity(true)
                .address("Marine Drive")
                .pincode("400020")
                .build();
        profile = entityManager.persistFlushFind(profile);
        assertThat(profile.getId()).isNotNull();

        // 5. FinancialYear
        FinancialYear fy = FinancialYear.builder()
                .yearCode("2024-25")
                .assessmentYear("2025-26")
                .startDate(LocalDate.of(2024, 4, 1))
                .endDate(LocalDate.of(2025, 3, 31))
                .isCurrent(true)
                .isFilingActive(true)
                .build();
        fy = entityManager.persistFlushFind(fy);
        assertThat(fy.getId()).isNotNull();

        // 6. TaxRegime
        TaxRegime regime = TaxRegime.builder()
                .regimeCode(RegimeType.NEW_REGIME)
                .name("New Tax Regime (Section 115BAC)")
                .description("Default regime")
                .isActive(true)
                .build();
        regime = entityManager.persistFlushFind(regime);
        assertThat(regime.getId()).isNotNull();

        // 7. IncomeCategory & 8. Income
        IncomeCategory incCat = IncomeCategory.builder()
                .categoryCode("SALARY")
                .categoryName("Salary Income")
                .isTaxable(true)
                .displayOrder(1)
                .build();
        incCat = entityManager.persistFlushFind(incCat);

        Income income = Income.builder()
                .user(user)
                .financialYear(fy)
                .incomeCategory(incCat)
                .sourceName("Tech Corp Salary")
                .grossAmount(new BigDecimal("1200000.00"))
                .exemptAmount(BigDecimal.ZERO)
                .taxableAmount(new BigDecimal("1200000.00"))
                .build();
        income = entityManager.persistFlushFind(income);
        assertThat(income.getId()).isNotNull();

        // 9. DeductionCategory & 10. Deduction
        DeductionCategory dedCat = DeductionCategory.builder()
                .sectionCode("SEC_80C")
                .sectionName("Section 80C")
                .maxLimit(new BigDecimal("150000.00"))
                .applicableRegime(ApplicableRegime.OLD_ONLY)
                .displayOrder(1)
                .build();
        dedCat = entityManager.persistFlushFind(dedCat);

        Deduction deduction = Deduction.builder()
                .user(user)
                .financialYear(fy)
                .deductionCategory(dedCat)
                .investmentName("PPF Account")
                .declaredAmount(new BigDecimal("150000.00"))
                .eligibleAmount(new BigDecimal("150000.00"))
                .build();
        deduction = entityManager.persistFlushFind(deduction);
        assertThat(deduction.getId()).isNotNull();

        // 11. TaxSlab
        TaxSlab slab = TaxSlab.builder()
                .financialYear(fy)
                .taxRegime(regime)
                .ageCategory(AgeCategory.GENERAL)
                .fromAmount(new BigDecimal("300000.01"))
                .toAmount(new BigDecimal("700000.00"))
                .ratePercentage(new BigDecimal("5.00"))
                .displayOrder(2)
                .isActive(true)
                .build();
        slab = entityManager.persistFlushFind(slab);
        assertThat(slab.getId()).isNotNull();

        // 12. TaxRule
        TaxRule rule = TaxRule.builder()
                .financialYear(fy)
                .taxRegime(regime)
                .ruleKey("STANDARD_DEDUCTION_SALARY")
                .ruleValue(new BigDecimal("75000.00"))
                .description("Standard deduction for salaried individuals")
                .isActive(true)
                .build();
        rule = entityManager.persistFlushFind(rule);
        assertThat(rule.getId()).isNotNull();

        // 13. TaxComponent
        TaxComponent comp = TaxComponent.builder()
                .componentCode("STANDARD_DEDUCTION")
                .componentName("Standard Deduction")
                .componentType(TaxComponentType.STANDARD_DEDUCTION)
                .build();
        comp = entityManager.persistFlushFind(comp);
        assertThat(comp.getId()).isNotNull();

        // 14. TaxCalculation & 15. TaxCalculationDetail
        TaxCalculation calc = TaxCalculation.builder()
                .user(user)
                .financialYear(fy)
                .taxRegime(regime)
                .grossIncome(new BigDecimal("1200000.00"))
                .standardDeduction(new BigDecimal("75000.00"))
                .netTaxableIncome(new BigDecimal("1125000.00"))
                .grossTax(new BigDecimal("68750.00"))
                .cess(new BigDecimal("2750.00"))
                .totalTaxPayable(new BigDecimal("71500.00"))
                .effectiveTaxRate(new BigDecimal("5.96"))
                .isFinalAssessment(true)
                .build();
        
        TaxCalculationDetail detail = TaxCalculationDetail.builder()
                .taxComponent(comp)
                .itemDescription("Standard Deduction ₹75,000 applied")
                .amount(new BigDecimal("75000.00"))
                .orderIndex(1)
                .build();
        calc.addDetail(detail);

        calc = entityManager.persistFlushFind(calc);
        assertThat(calc.getId()).isNotNull();
        assertThat(calc.getCalculationDetails()).hasSize(1);

        // 16. Document
        Document doc = Document.builder()
                .user(user)
                .financialYear(fy)
                .documentCategory(com.taxease.dto.enums.DocumentCategory.FORM_16)
                .fileName("Form16_2024_25.pdf")
                .originalFileName("Form16.pdf")
                .contentType("application/pdf")
                .fileSizeBytes(1024000L)
                .storagePath("/uploads/documents/Form16_2024_25.pdf")
                .sha256Checksum("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855")
                .uploadStatus(UploadStatus.VERIFIED)
                .build();
        doc = entityManager.persistFlushFind(doc);
        assertThat(doc.getId()).isNotNull();

        // 17. Notification
        Notification notif = Notification.builder()
                .user(user)
                .title("Filing Reminder")
                .message("Review your tax estimation for FY 2024-25")
                .type(NotificationType.TAX_REMINDER)
                .isRead(false)
                .build();
        notif = entityManager.persistFlushFind(notif);
        assertThat(notif.getId()).isNotNull();

        // 18. AIConversation & 19. AIMessage
        AIConversation conv = AIConversation.builder()
                .user(user)
                .taxCalculation(calc)
                .title("Tax Saving Advice FY 24-25")
                .contextJson("{\"grossIncome\": 1200000, \"totalTaxPayable\": 71500}")
                .totalTokensUsed(350)
                .build();
        
        AIMessage msg = AIMessage.builder()
                .senderRole(MessageRole.USER)
                .content("How can I reduce tax further under New Regime?")
                .tokensUsed(20)
                .sequenceNumber(1)
                .build();
        conv.addMessage(msg);

        conv = entityManager.persistFlushFind(conv);
        assertThat(conv.getId()).isNotNull();
        assertThat(conv.getMessages()).hasSize(1);

        // 20. AuditLog
        AuditLog audit = AuditLog.builder()
                .user(user)
                .action(AuditActionType.TAX_CALCULATION_RUN)
                .resourceName("TaxCalculation")
                .resourceId(calc.getId().toString())
                .ipAddress("127.0.0.1")
                .userAgent("Mozilla/5.0")
                .details("Calculation run for FY 2024-25")
                .build();
        audit = entityManager.persistFlushFind(audit);
        assertThat(audit.getId()).isNotNull();

        // Query Repositories to verify JPA methods
        Optional<User> foundUser = userRepository.findByEmail("test.taxpayer@taxease.com");
        assertThat(foundUser).isPresent();
        assertThat(foundUser.get().getFullName()).isEqualTo("Test Taxpayer");

        Optional<TaxCalculation> foundCalc = taxCalculationRepository.findByUuid(calc.getUuid());
        assertThat(foundCalc).isPresent();
        assertThat(foundCalc.get().getTotalTaxPayable()).isEqualByComparingTo("71500.00");
    }
}

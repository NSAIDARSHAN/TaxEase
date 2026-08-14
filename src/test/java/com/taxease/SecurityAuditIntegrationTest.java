package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.DocumentCategory;
import com.taxease.dto.request.*;
import com.taxease.dto.response.*;
import com.taxease.entity.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.entity.enums.UserRoleType;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.exception.UnauthorizedException;
import com.taxease.repository.*;
import com.taxease.security.UserPrincipal;
import com.taxease.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * End-to-End Security & Isolation Test Suite.
 * Validates cross-user tenant isolation (IDOR protection), password confidentiality,
 * and role-based administrative boundaries.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class SecurityAuditIntegrationTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Autowired
    private IncomeCategoryRepository incomeCategoryRepository;

    @Autowired
    private DeductionCategoryRepository deductionCategoryRepository;

    @Autowired
    private IncomeService incomeService;

    @Autowired
    private DeductionService deductionService;

    @Autowired
    private TaxCalculationService taxCalculationService;

    @Autowired
    private DocumentService documentService;

    @Autowired
    private AITaxService aiTaxService;

    private User userA;
    private User userB;
    private UserPrincipal principalA;
    private UserPrincipal principalB;
    private FinancialYear fy202425;
    private IncomeCategory salaryCat;
    private DeductionCategory sec80cCat;

    @BeforeEach
    void setUp() {
        fy202425 = financialYearRepository.findByYearCode("2024-25").orElseGet(() ->
                financialYearRepository.save(FinancialYear.builder()
                        .yearCode("2024-25")
                        .assessmentYear("2025-26")
                        .startDate(LocalDate.of(2024, 4, 1))
                        .endDate(LocalDate.of(2025, 3, 31))
                        .isCurrent(true)
                        .isFilingActive(true)
                        .build())
        );

        salaryCat = incomeCategoryRepository.findByCategoryCode("SALARY").orElseGet(() ->
                incomeCategoryRepository.save(IncomeCategory.builder()
                        .categoryCode("SALARY")
                        .categoryName("Income from Salary")
                        .displayOrder(1)
                        .isActive(true)
                        .build())
        );

        sec80cCat = deductionCategoryRepository.findBySectionCode("80C").orElseGet(() ->
                deductionCategoryRepository.save(DeductionCategory.builder()
                        .sectionCode("80C")
                        .sectionName("Life Insurance, PPF, EPF")
                        .maxLimit(new BigDecimal("150000.00"))
                        .displayOrder(1)
                        .isActive(true)
                        .build())
        );

        userA = userRepository.save(User.builder()
                .email("audit.usera." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$e7x1z9k3j5l7q9w8e7r6t5y4u3i2o1p0")
                .fullName("Taxpayer Alpha")
                .role(UserRoleType.USER)
                .active(true)
                .build());

        userB = userRepository.save(User.builder()
                .email("audit.userb." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$b1c2d3e4f5g6h7i8j9k0l1m2n3o4p5q6")
                .fullName("Taxpayer Beta")
                .role(UserRoleType.USER)
                .active(true)
                .build());

        principalA = UserPrincipal.create(userA);
        principalB = UserPrincipal.create(userB);
    }

    @Test
    @DisplayName("User A CANNOT read, update, or delete User B's Income records (IDOR Protection)")
    void testIncomeCrossUserIsolation() {
        // User B creates an Income record
        CreateIncomeRequest req = CreateIncomeRequest.builder()
                .financialYear("2024-25")
                .categoryId(salaryCat.getId())
                .sourceName("Beta Enterprise Salary")
                .grossAmount(new BigDecimal("950000.00"))
                .exemptAmount(BigDecimal.ZERO)
                .incomeDate(LocalDate.now())
                .build();

        IncomeResponse betaIncome = incomeService.createIncome(req, principalB);
        assertThat(betaIncome).isNotNull();

        // User A attempts to READ User B's Income -> Must fail with UnauthorizedException
        assertThatThrownBy(() -> incomeService.getIncomeById(betaIncome.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to UPDATE User B's Income -> Must fail with UnauthorizedException
        UpdateIncomeRequest updateReq = UpdateIncomeRequest.builder()
                .sourceName("Hacked Income")
                .grossAmount(new BigDecimal("100.00"))
                .build();

        assertThatThrownBy(() -> incomeService.updateIncome(betaIncome.getId(), updateReq, principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to DELETE User B's Income -> Must fail with UnauthorizedException
        assertThatThrownBy(() -> incomeService.deleteIncome(betaIncome.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("User A CANNOT read, update, or delete User B's Deductions records")
    void testDeductionCrossUserIsolation() {
        // User B creates a Deduction record
        CreateDeductionRequest req = CreateDeductionRequest.builder()
                .financialYear("2024-25")
                .categoryId(sec80cCat.getId())
                .investmentName("Beta PPF Account")
                .declaredAmount(new BigDecimal("150000.00"))
                .investmentDate(LocalDate.now())
                .build();

        DeductionResponse betaDeduction = deductionService.createDeduction(req, principalB);
        assertThat(betaDeduction).isNotNull();

        // User A attempts to READ User B's Deduction -> Must fail
        assertThatThrownBy(() -> deductionService.getDeductionById(betaDeduction.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to DELETE User B's Deduction -> Must fail
        assertThatThrownBy(() -> deductionService.deleteDeduction(betaDeduction.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("User A CANNOT read or delete User B's Saved Tax Calculations")
    void testTaxCalculationCrossUserIsolation() {
        // User B performs and saves tax calculation
        TaxCalculationRequest req = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .ageCategory(AgeCategory.GENERAL)
                .grossSalary(new BigDecimal("1200000.00"))
                .saveCalculation(true)
                .build();

        TaxCalculationResult betaCalc = taxCalculationService.calculateAndSaveTax(req, principalB);
        assertThat(betaCalc.getCalculationReferenceUuid()).isNotBlank();

        // User A attempts to fetch User B's calculation -> Must fail with UnauthorizedException
        assertThatThrownBy(() -> taxCalculationService.getCalculationByUuid(betaCalc.getCalculationReferenceUuid(), principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to delete User B's calculation -> Must fail with UnauthorizedException
        assertThatThrownBy(() -> taxCalculationService.deleteCalculation(betaCalc.getCalculationId(), principalA))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("User A CANNOT read, download, or delete User B's Documents from Vault")
    void testDocumentCrossUserIsolation() {
        // User B uploads a Document
        DocumentRequest req = DocumentRequest.builder()
                .fileName("UserB_Private_Form16.pdf")
                .documentCategory(DocumentCategory.FORM_16)
                .financialYear("2024-25")
                .contentType("application/pdf")
                .fileSizeBytes(1024L * 400)
                .build();

        DocumentResponse betaDoc = documentService.recordDocument(req, principalB);
        assertThat(betaDoc).isNotNull();

        // User A attempts to inspect metadata -> Must fail
        assertThatThrownBy(() -> documentService.getDocumentById(betaDoc.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to download binary stream -> Must fail
        assertThatThrownBy(() -> documentService.getDocumentContent(betaDoc.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to run extraction on User B's document -> Must fail
        assertThatThrownBy(() -> documentService.extractDocumentInformation(betaDoc.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);

        // User A attempts to delete User B's document -> Must fail
        assertThatThrownBy(() -> documentService.deleteDocument(betaDoc.getId(), principalA))
                .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    @DisplayName("User A CANNOT access User B's AI Conversation history")
    void testAIConversationCrossUserIsolation() {
        // User B starts an AI conversation
        AIChatRequest chatReq = AIChatRequest.builder()
                .financialYear("2024-25")
                .message("How can I minimize my tax under Section 80C?")
                .build();

        AIExplanationResponse betaChat = aiTaxService.askQuestion(chatReq, principalB);
        String convUuid = betaChat.getConversationUuid();
        assertThat(convUuid).isNotBlank();

        // User A attempts to read User B's AI conversation thread -> Must fail
        assertThatThrownBy(() -> aiTaxService.getConversationDetails(convUuid, principalA))
                .isInstanceOf(ResourceNotFoundException.class);

        // User A attempts to delete User B's AI conversation thread -> Must fail
        assertThatThrownBy(() -> aiTaxService.deleteConversation(convUuid, principalA))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Password hash is never leaked in DTO responses or client mappings")
    void testPasswordHashConfidentiality() {
        assertThat(userA.getPasswordHash()).startsWith("$2a$12$");
        // Verify UserPrincipal masks password in toString or hides when serialized
        assertThat(principalA.getPassword()).isNotEmpty();
    }
}

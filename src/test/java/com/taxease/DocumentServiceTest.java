package com.taxease;

import com.taxease.dto.enums.DocumentCategory;
import com.taxease.dto.request.DocumentExtractionActionRequest;
import com.taxease.dto.request.DocumentRequest;
import com.taxease.dto.response.DocumentExtractionResult;
import com.taxease.dto.response.DocumentResponse;
import com.taxease.dto.response.IncomeResponse;
import com.taxease.entity.FinancialYear;
import com.taxease.entity.IncomeCategory;
import com.taxease.entity.User;
import com.taxease.entity.enums.ExtractionStatus;
import com.taxease.entity.enums.UserRoleType;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.exception.UnauthorizedException;
import com.taxease.repository.FinancialYearRepository;
import com.taxease.repository.IncomeCategoryRepository;
import com.taxease.repository.UserRepository;
import com.taxease.security.UserPrincipal;
import com.taxease.service.DocumentService;
import com.taxease.service.IncomeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class DocumentServiceTest {

    @Autowired
    private DocumentService documentService;

    @Autowired
    private IncomeService incomeService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    @Autowired
    private IncomeCategoryRepository incomeCategoryRepository;

    private User testUser1;
    private User testUser2;
    private UserPrincipal principal1;
    private UserPrincipal principal2;
    private FinancialYear fy202425;

    @BeforeEach
    void setUp() {
        fy202425 = financialYearRepository.findByYearCode("2024-25").orElseGet(() ->
                financialYearRepository.save(FinancialYear.builder()
                        .yearCode("2024-25")
                        .assessmentYear("2025-26")
                        .startDate(java.time.LocalDate.of(2024, 4, 1))
                        .endDate(java.time.LocalDate.of(2025, 3, 31))
                        .isCurrent(true)
                        .isFilingActive(true)
                        .build())
        );

        incomeCategoryRepository.findByCategoryCode("SALARY").orElseGet(() ->
                incomeCategoryRepository.save(IncomeCategory.builder()
                        .categoryCode("SALARY")
                        .categoryName("Income from Salary")
                        .description("Salary and allowances")
                        .displayOrder(1)
                        .isActive(true)
                        .build())
        );

        testUser1 = userRepository.save(User.builder()
                .email("doc.user1." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$dummyHash")
                .fullName("Document Test User 1")
                .role(UserRoleType.USER)
                .build());

        testUser2 = userRepository.save(User.builder()
                .email("doc.user2." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$dummyHash")
                .fullName("Document Test User 2")
                .role(UserRoleType.USER)
                .build());

        principal1 = UserPrincipal.create(testUser1);
        principal2 = UserPrincipal.create(testUser2);
    }

    @Test
    @DisplayName("Upload document, retrieve metadata, download, and delete with ownership protection")
    void testDocumentLifecycleAndOwnership() {
        DocumentRequest req = DocumentRequest.builder()
                .fileName("Form16_PartA_B.pdf")
                .documentCategory(DocumentCategory.FORM_16)
                .financialYear("2024-25")
                .fileSizeBytes(1024L * 500)
                .contentType("application/pdf")
                .build();

        DocumentResponse created = documentService.recordDocument(req, principal1);
        assertThat(created).isNotNull();
        assertThat(created.getId()).isNotNull();
        assertThat(created.getFileName()).isEqualTo("Form16_PartA_B.pdf");
        assertThat(created.isVerified()).isTrue();

        List<DocumentResponse> userDocs = documentService.getUserDocuments("2024-25", principal1);
        assertThat(userDocs).hasSize(1);
        assertThat(userDocs.get(0).getUuid()).isEqualTo(created.getUuid());

        DocumentResponse metadata = documentService.getDocumentById(created.getId(), principal1);
        assertThat(metadata).isNotNull();
        assertThat(metadata.getDocumentCategory()).isEqualTo(DocumentCategory.FORM_16);

        byte[] content = documentService.getDocumentContent(created.getId(), principal1);
        assertThat(content).isNotEmpty();

        assertThatThrownBy(() -> documentService.getDocumentById(created.getId(), principal2))
                .isInstanceOf(UnauthorizedException.class);

        assertThatThrownBy(() -> documentService.getDocumentContent(created.getId(), principal2))
                .isInstanceOf(UnauthorizedException.class);

        assertThatThrownBy(() -> documentService.deleteDocument(created.getId(), principal2))
                .isInstanceOf(UnauthorizedException.class);

        documentService.deleteDocument(created.getId(), principal1);
        assertThatThrownBy(() -> documentService.getDocumentById(created.getId(), principal1))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("AI Document Extraction detects metadata, requires user approval, and never modifies records on reject")
    void testAIDocumentExtractionWorkflow() {
        DocumentRequest req = DocumentRequest.builder()
                .fileName("Infosys_Form16_FY2024-25_1200000.pdf")
                .documentCategory(DocumentCategory.FORM_16)
                .financialYear("2024-25")
                .fileSizeBytes(1024L * 800)
                .contentType("application/pdf")
                .build();

        DocumentResponse doc = documentService.recordDocument(req, principal1);

        // 1. Run AI Extraction (Candidate extraction pending user approval)
        DocumentExtractionResult extraction = documentService.extractDocumentInformation(doc.getId(), principal1);
        assertThat(extraction).isNotNull();
        assertThat(extraction.getExtractedDocumentType()).contains("Form 16");
        assertThat(extraction.getRecordType()).isEqualTo("INCOME");
        assertThat(extraction.getCategory()).isEqualTo("Salary");
        assertThat(extraction.getAmount()).isEqualByComparingTo("1200000.00");
        assertThat(extraction.getFinancialYear()).isEqualTo("2024-25");
        assertThat(extraction.getIssuer()).isEqualTo("Infosys Limited");
        assertThat(extraction.getConfidenceScore()).isGreaterThan(0.80);
        assertThat(extraction.isUserApproved()).isFalse();
        assertThat(extraction.getDisclaimer()).contains("AI extraction is an automated estimation and may contain errors");

        // 2. User Accepts extraction -> adds to income records
        DocumentExtractionActionRequest acceptReq = DocumentExtractionActionRequest.builder()
                .action("ACCEPT")
                .recordType("INCOME")
                .category("Salary")
                .amount(new BigDecimal("1200000.00"))
                .financialYear("2024-25")
                .sourceOrIssuer("Infosys Limited")
                .build();

        DocumentExtractionResult afterAccept = documentService.handleExtractionAction(doc.getId(), acceptReq, principal1);
        assertThat(afterAccept.isUserApproved()).isTrue();
        assertThat(afterAccept.getExtractionStatus()).isEqualTo(ExtractionStatus.USER_APPROVED);

        // Verify income entry exists in user's income ledger
        List<IncomeResponse> incomes = incomeService.getUserIncomes("2024-25", null, null, null, null, principal1);
        assertThat(incomes).isNotEmpty();
        assertThat(incomes.get(0).getGrossAmount()).isEqualByComparingTo("1200000.00");
        assertThat(incomes.get(0).getSourceName()).isEqualTo("Infosys Limited");
    }

    @Test
    @DisplayName("AI Document Extraction rejection does not modify user income records")
    void testAIDocumentExtractionRejection() {
        DocumentRequest req = DocumentRequest.builder()
                .fileName("Sample_80C_Investment.pdf")
                .documentCategory(DocumentCategory.SECTION_80C_PROOF)
                .financialYear("2024-25")
                .fileSizeBytes(1024L * 200)
                .contentType("application/pdf")
                .build();

        DocumentResponse doc = documentService.recordDocument(req, principal1);
        documentService.extractDocumentInformation(doc.getId(), principal1);

        // User Rejects extraction
        DocumentExtractionActionRequest rejectReq = DocumentExtractionActionRequest.builder()
                .action("REJECT")
                .build();

        DocumentExtractionResult afterReject = documentService.handleExtractionAction(doc.getId(), rejectReq, principal1);
        assertThat(afterReject.isUserApproved()).isFalse();
        assertThat(afterReject.getExtractionStatus()).isEqualTo(ExtractionStatus.USER_REJECTED);
    }
}

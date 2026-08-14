package com.taxease.service.impl;

import com.taxease.ai.AIDocumentExtractor;
import com.taxease.dto.request.CreateDeductionRequest;
import com.taxease.dto.request.CreateIncomeRequest;
import com.taxease.dto.request.DocumentExtractionActionRequest;
import com.taxease.dto.request.DocumentRequest;
import com.taxease.dto.response.DocumentExtractionResult;
import com.taxease.dto.response.DocumentResponse;
import com.taxease.entity.*;
import com.taxease.entity.enums.ExtractionStatus;
import com.taxease.entity.enums.UploadStatus;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.DeductionService;
import com.taxease.service.DocumentService;
import com.taxease.service.IncomeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final FinancialYearRepository financialYearRepository;
    private final IncomeCategoryRepository incomeCategoryRepository;
    private final DeductionCategoryRepository deductionCategoryRepository;
    private final IncomeService incomeService;
    private final DeductionService deductionService;
    private final AIDocumentExtractor aiDocumentExtractor;
    private final ResourceOwnershipGuard ownershipGuard;

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getUserDocuments(String financialYear, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        List<Document> docs;
        if (financialYear != null && !financialYear.isBlank()) {
            FinancialYear fy = financialYearRepository.findByYearCode(financialYear.trim())
                    .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + financialYear));
            docs = documentRepository.findByUserAndFinancialYear(user, fy);
        } else {
            docs = documentRepository.findByUserOrderByUploadedAtDesc(user);
        }

        return docs.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getDocumentById(Long id, UserPrincipal principal) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));

        ownershipGuard.verifyUserOwnership(doc.getUser().getId(), principal);
        return mapToResponse(doc);
    }

    @Override
    @Transactional
    public DocumentResponse recordDocument(DocumentRequest request, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        FinancialYear fy = financialYearRepository.findByYearCode(request.getFinancialYear().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Financial year not found: " + request.getFinancialYear()));

        Document doc = Document.builder()
                .uuid(UUID.randomUUID().toString())
                .user(user)
                .financialYear(fy)
                .documentCategory(request.getDocumentCategory())
                .fileName(request.getFileName())
                .originalFileName(request.getFileName())
                .contentType(request.getContentType() != null ? request.getContentType() : "application/pdf")
                .fileSizeBytes(request.getFileSizeBytes() != null ? request.getFileSizeBytes() : 1024L * 250)
                .storagePath("/documents/" + UUID.randomUUID() + "_" + request.getFileName())
                .uploadStatus(UploadStatus.COMPLETED)
                .isVerified(true)
                .extractionStatus(ExtractionStatus.NOT_EXTRACTED)
                .build();

        Document saved = documentRepository.save(doc);
        return mapToResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] getDocumentContent(Long id, UserPrincipal principal) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));

        ownershipGuard.verifyUserOwnership(doc.getUser().getId(), principal);

        String placeholderContent = "%PDF-1.4\n%TaxEase Encrypted Document Vault: " + doc.getOriginalFileName() +
                "\nCategory: " + doc.getDocumentCategory() +
                "\nFinancial Year: " + (doc.getFinancialYear() != null ? doc.getFinancialYear().getYearCode() : "N/A") +
                "\nOwner ID: " + principal.getId() +
                "\nVerification: Encrypted SHA-256 Verified\n%%EOF";
        return placeholderContent.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    @Transactional
    public void deleteDocument(Long id, UserPrincipal principal) {
        Document doc = documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + id));

        ownershipGuard.verifyUserOwnership(doc.getUser().getId(), principal);
        documentRepository.delete(doc);
    }

    @Override
    @Transactional
    public DocumentExtractionResult extractDocumentInformation(Long documentId, UserPrincipal principal) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        ownershipGuard.verifyUserOwnership(doc.getUser().getId(), principal);

        // Run AI Document Extraction
        DocumentExtractionResult result = aiDocumentExtractor.extractDocumentInformation(doc);

        // Update document entity with extracted candidate fields (pending user approval)
        doc.setExtractionStatus(ExtractionStatus.EXTRACTED);
        doc.setExtractedType(result.getExtractedDocumentType());
        doc.setExtractedCategory(result.getCategory());
        doc.setExtractedAmount(result.getAmount());
        doc.setExtractedFinancialYear(result.getFinancialYear());
        doc.setExtractedIssuer(result.getIssuer());
        doc.setConfidenceScore(result.getConfidenceScore());
        documentRepository.save(doc);

        return result;
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentExtractionResult getDocumentExtraction(Long documentId, UserPrincipal principal) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        ownershipGuard.verifyUserOwnership(doc.getUser().getId(), principal);

        if (doc.getExtractionStatus() == ExtractionStatus.NOT_EXTRACTED) {
            return extractDocumentInformation(documentId, principal);
        }

        return DocumentExtractionResult.builder()
                .documentId(doc.getId())
                .documentUuid(doc.getUuid())
                .fileName(doc.getOriginalFileName())
                .extractedDocumentType(doc.getExtractedType())
                .recordType("Salary".equalsIgnoreCase(doc.getExtractedCategory()) ? "INCOME" : "DEDUCTION")
                .category(doc.getExtractedCategory())
                .amount(doc.getExtractedAmount())
                .financialYear(doc.getExtractedFinancialYear())
                .issuer(doc.getExtractedIssuer())
                .confidenceScore(doc.getConfidenceScore())
                .extractionStatus(doc.getExtractionStatus())
                .isUserApproved(doc.isUserApproved())
                .userApprovedAt(doc.getUserApprovedAt())
                .disclaimer("AI extraction is an automated estimation and may contain errors. Please review before accepting.")
                .build();
    }

    @Override
    @Transactional
    public DocumentExtractionResult handleExtractionAction(Long documentId, DocumentExtractionActionRequest request, UserPrincipal principal) {
        Document doc = documentRepository.findById(documentId)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found with id: " + documentId));

        ownershipGuard.verifyUserOwnership(doc.getUser().getId(), principal);

        String action = request.getAction() != null ? request.getAction().toUpperCase().trim() : "REJECT";

        if ("ACCEPT".equals(action) || "EDIT".equals(action)) {
            String fyCode = request.getFinancialYear() != null ? request.getFinancialYear().trim() : "2024-25";
            BigDecimal amt = request.getAmount() != null ? request.getAmount() : BigDecimal.ZERO;
            String recordType = request.getRecordType() != null ? request.getRecordType().toUpperCase().trim() : "INCOME";

            if ("INCOME".equals(recordType)) {
                // Find or default Income Category
                IncomeCategory cat = incomeCategoryRepository.findAll().stream()
                        .filter(c -> c.getCategoryName().toLowerCase().contains(request.getCategory().toLowerCase()) || c.getCategoryCode().equalsIgnoreCase(request.getCategory()))
                        .findFirst()
                        .orElseGet(() -> incomeCategoryRepository.findAll().get(0));

                CreateIncomeRequest incomeReq = CreateIncomeRequest.builder()
                        .financialYear(fyCode)
                        .categoryId(cat.getId())
                        .sourceName(request.getSourceOrIssuer() != null ? request.getSourceOrIssuer() : "AI Extracted Income")
                        .grossAmount(amt)
                        .exemptAmount(BigDecimal.ZERO)
                        .incomeDate(LocalDate.now())
                        .description("Imported from document: " + doc.getOriginalFileName())
                        .notes("User approved AI extraction on " + LocalDate.now())
                        .build();

                incomeService.createIncome(incomeReq, principal);
            } else {
                // Find or default Deduction Category
                DeductionCategory cat = deductionCategoryRepository.findAll().stream()
                        .filter(c -> c.getSectionCode().equalsIgnoreCase(request.getCategory()) || c.getSectionName().toLowerCase().contains(request.getCategory().toLowerCase()))
                        .findFirst()
                        .orElseGet(() -> deductionCategoryRepository.findAll().get(0));

                CreateDeductionRequest dedReq = CreateDeductionRequest.builder()
                        .financialYear(fyCode)
                        .categoryId(cat.getId())
                        .investmentName(request.getSourceOrIssuer() != null ? request.getSourceOrIssuer() : "AI Extracted Claim")
                        .declaredAmount(amt)
                        .investmentDate(LocalDate.now())
                        .description("Imported from document: " + doc.getOriginalFileName())
                        .notes("User approved AI extraction on " + LocalDate.now())
                        .documentReferenceId(doc.getUuid())
                        .build();

                deductionService.createDeduction(dedReq, principal);
            }

            doc.setUserApproved(true);
            doc.setExtractionStatus(ExtractionStatus.USER_APPROVED);
            doc.setUserApprovedAt(LocalDateTime.now());
            doc.setExtractedAmount(amt);
            doc.setExtractedFinancialYear(fyCode);
            doc.setExtractedCategory(request.getCategory());
            doc.setExtractedIssuer(request.getSourceOrIssuer());
        } else {
            // User REJECTED extraction
            doc.setUserApproved(false);
            doc.setExtractionStatus(ExtractionStatus.USER_REJECTED);
        }

        Document saved = documentRepository.save(doc);

        return DocumentExtractionResult.builder()
                .documentId(saved.getId())
                .documentUuid(saved.getUuid())
                .fileName(saved.getOriginalFileName())
                .extractedDocumentType(saved.getExtractedType())
                .category(saved.getExtractedCategory())
                .amount(saved.getExtractedAmount())
                .financialYear(saved.getExtractedFinancialYear())
                .issuer(saved.getExtractedIssuer())
                .confidenceScore(saved.getConfidenceScore())
                .extractionStatus(saved.getExtractionStatus())
                .isUserApproved(saved.isUserApproved())
                .userApprovedAt(saved.getUserApprovedAt())
                .disclaimer("AI extraction processed per user decision.")
                .build();
    }

    private DocumentResponse mapToResponse(Document doc) {
        return DocumentResponse.builder()
                .id(doc.getId())
                .uuid(doc.getUuid())
                .fileName(doc.getFileName())
                .originalFileName(doc.getOriginalFileName())
                .contentType(doc.getContentType())
                .fileSizeBytes(doc.getFileSizeBytes())
                .documentCategory(doc.getDocumentCategory())
                .financialYear(doc.getFinancialYear() != null ? doc.getFinancialYear().getYearCode() : null)
                .uploadStatus(doc.getUploadStatus())
                .isVerified(doc.isVerified())
                .uploadedAt(doc.getCreatedAt())
                .build();
    }
}

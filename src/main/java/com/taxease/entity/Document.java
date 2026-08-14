package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.taxease.dto.enums.DocumentCategory;
import com.taxease.entity.enums.ExtractionStatus;
import com.taxease.entity.enums.UploadStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Tax Document Vault Entity with AI-Assisted Information Extraction metadata.
 */
@Entity
@Table(name = "documents", indexes = {
        @Index(name = "idx_documents_user", columnList = "user_id"),
        @Index(name = "idx_documents_uuid", columnList = "uuid", unique = true),
        @Index(name = "idx_documents_category", columnList = "document_category")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uuid", length = 36, nullable = false, unique = true, updatable = false)
    @Builder.Default
    private String uuid = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_documents_user"))
    @JsonIgnore
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "financial_year_id", foreignKey = @ForeignKey(name = "fk_documents_fy"))
    private FinancialYear financialYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "document_category", length = 50, nullable = false)
    private DocumentCategory documentCategory;

    @Column(name = "file_name", length = 255, nullable = false)
    private String fileName;

    @Column(name = "original_file_name", length = 255, nullable = false)
    private String originalFileName;

    @Column(name = "content_type", length = 100, nullable = false)
    private String contentType;

    @Column(name = "file_size_bytes", nullable = false)
    private Long fileSizeBytes;

    @Column(name = "storage_path", length = 500, nullable = false)
    private String storagePath;

    @Column(name = "sha256_checksum", length = 64)
    private String sha256Checksum;

    @Enumerated(EnumType.STRING)
    @Column(name = "upload_status", length = 20, nullable = false)
    @Builder.Default
    private UploadStatus uploadStatus = UploadStatus.VERIFIED;

    @Column(name = "is_verified", nullable = false)
    @Builder.Default
    private boolean isVerified = true;

    @Column(name = "notes", length = 500)
    private String notes;

    // AI Extraction Fields
    @Enumerated(EnumType.STRING)
    @Column(name = "extraction_status", length = 30, nullable = false)
    @Builder.Default
    private ExtractionStatus extractionStatus = ExtractionStatus.NOT_EXTRACTED;

    @Column(name = "extracted_type", length = 100)
    private String extractedType;

    @Column(name = "extracted_category", length = 100)
    private String extractedCategory;

    @Column(name = "extracted_amount", precision = 15, scale = 2)
    private BigDecimal extractedAmount;

    @Column(name = "extracted_fy", length = 20)
    private String extractedFinancialYear;

    @Column(name = "extracted_issuer", length = 200)
    private String extractedIssuer;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(name = "is_user_approved", nullable = false)
    @Builder.Default
    private boolean isUserApproved = false;

    @Column(name = "user_approved_at")
    private LocalDateTime userApprovedAt;
}

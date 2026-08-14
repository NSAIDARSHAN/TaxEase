package com.taxease.dto.response;

import com.taxease.entity.enums.ExtractionStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentExtractionResult {

    private Long documentId;
    private String documentUuid;
    private String fileName;
    private String extractedDocumentType;
    private String recordType; // INCOME or DEDUCTION
    private String category;
    private BigDecimal amount;
    private String financialYear;
    private String issuer;
    private String notes;
    private Double confidenceScore;
    private ExtractionStatus extractionStatus;
    private boolean isUserApproved;
    private LocalDateTime userApprovedAt;
    private String disclaimer;
}

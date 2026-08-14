package com.taxease.controller;

import com.taxease.dto.request.DocumentExtractionActionRequest;
import com.taxease.dto.request.DocumentRequest;
import com.taxease.dto.response.ApiResponse;
import com.taxease.dto.response.DocumentExtractionResult;
import com.taxease.dto.response.DocumentResponse;
import com.taxease.security.UserPrincipal;
import com.taxease.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/documents", "/api/documents"})
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentResponse>>> getUserDocuments(
            @RequestParam(required = false) String financialYear,
            @AuthenticationPrincipal UserPrincipal principal) {
        List<DocumentResponse> documents = documentService.getUserDocuments(financialYear, principal);
        return ResponseEntity.ok(ApiResponse.success(documents, "Documents retrieved successfully"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentResponse>> getDocumentById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        DocumentResponse doc = documentService.getDocumentById(id, principal);
        return ResponseEntity.ok(ApiResponse.success(doc, "Document metadata retrieved successfully"));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<DocumentResponse>> recordDocument(
            @Valid @RequestBody DocumentRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DocumentResponse response = documentService.recordDocument(request, principal);
        return new ResponseEntity<>(ApiResponse.success(response, "Document recorded successfully"), HttpStatus.CREATED);
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> downloadDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        DocumentResponse meta = documentService.getDocumentById(id, principal);
        byte[] content = documentService.getDocumentContent(id, principal);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + meta.getFileName() + "\"")
                .body(content);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        documentService.deleteDocument(id, principal);
        return ResponseEntity.ok(ApiResponse.success(null, "Document deleted successfully"));
    }

    @PostMapping("/{id}/extract")
    public ResponseEntity<ApiResponse<DocumentExtractionResult>> extractDocumentInformation(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        DocumentExtractionResult result = documentService.extractDocumentInformation(id, principal);
        return ResponseEntity.ok(ApiResponse.success(result, "AI document extraction completed"));
    }

    @GetMapping("/{id}/extraction")
    public ResponseEntity<ApiResponse<DocumentExtractionResult>> getDocumentExtraction(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        DocumentExtractionResult result = documentService.getDocumentExtraction(id, principal);
        return ResponseEntity.ok(ApiResponse.success(result, "Extraction status retrieved"));
    }

    @PostMapping("/{id}/extraction/action")
    public ResponseEntity<ApiResponse<DocumentExtractionResult>> handleExtractionAction(
            @PathVariable Long id,
            @Valid @RequestBody DocumentExtractionActionRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        DocumentExtractionResult result = documentService.handleExtractionAction(id, request, principal);
        return ResponseEntity.ok(ApiResponse.success(result, "Document extraction action processed"));
    }
}

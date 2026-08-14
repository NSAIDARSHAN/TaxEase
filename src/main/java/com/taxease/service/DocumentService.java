package com.taxease.service;

import com.taxease.dto.request.DocumentExtractionActionRequest;
import com.taxease.dto.request.DocumentRequest;
import com.taxease.dto.response.DocumentExtractionResult;
import com.taxease.dto.response.DocumentResponse;
import com.taxease.security.UserPrincipal;

import java.util.List;

public interface DocumentService {

    List<DocumentResponse> getUserDocuments(String financialYear, UserPrincipal principal);

    DocumentResponse getDocumentById(Long id, UserPrincipal principal);

    DocumentResponse recordDocument(DocumentRequest request, UserPrincipal principal);

    byte[] getDocumentContent(Long id, UserPrincipal principal);

    void deleteDocument(Long id, UserPrincipal principal);

    DocumentExtractionResult extractDocumentInformation(Long documentId, UserPrincipal principal);

    DocumentExtractionResult handleExtractionAction(Long documentId, DocumentExtractionActionRequest request, UserPrincipal principal);

    DocumentExtractionResult getDocumentExtraction(Long documentId, UserPrincipal principal);
}

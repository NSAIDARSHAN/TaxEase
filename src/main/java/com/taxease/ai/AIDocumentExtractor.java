package com.taxease.ai;

import com.taxease.dto.response.DocumentExtractionResult;
import com.taxease.entity.Document;

/**
 * Service Abstraction for AI-Assisted Document Information Extraction.
 */
public interface AIDocumentExtractor {

    DocumentExtractionResult extractDocumentInformation(Document document);
}

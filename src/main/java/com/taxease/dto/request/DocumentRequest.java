package com.taxease.dto.request;

import com.taxease.dto.enums.DocumentCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentRequest {

    @NotBlank(message = "Document name is required")
    private String fileName;

    @NotNull(message = "Document category is required")
    private DocumentCategory documentCategory;

    @NotBlank(message = "Financial year is required (e.g. 2024-25)")
    private String financialYear;

    private Long fileSizeBytes;
    private String contentType;
}

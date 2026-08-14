package com.taxease.dto.response;

import com.taxease.dto.enums.DocumentCategory;
import com.taxease.entity.enums.UploadStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {

    private Long id;
    private String uuid;
    private String fileName;
    private String originalFileName;
    private String contentType;
    private Long fileSizeBytes;
    private DocumentCategory documentCategory;
    private String financialYear;
    private UploadStatus uploadStatus;
    private boolean isVerified;
    private LocalDateTime uploadedAt;
}

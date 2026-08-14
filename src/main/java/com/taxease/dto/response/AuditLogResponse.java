package com.taxease.dto.response;

import com.taxease.entity.enums.AuditActionType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditLogResponse {

    private Long id;
    private String userEmail;
    private AuditActionType action;
    private String resourceName;
    private String resourceId;
    private String ipAddress;
    private String userAgent;
    private String details;
    private LocalDateTime createdAt;
}

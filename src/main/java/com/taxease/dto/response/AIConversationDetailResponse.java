package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIConversationDetailResponse {

    private String uuid;
    private String title;
    private String calculationReferenceUuid;
    private String financialYear;
    private LocalDateTime createdAt;
    private List<AIMessageDTO> messages;
}

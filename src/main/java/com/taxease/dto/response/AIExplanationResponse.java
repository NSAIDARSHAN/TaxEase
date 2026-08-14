package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIExplanationResponse {

    private String conversationUuid;
    private String reply;
    private String calculationReferenceUuid;
    private String disclaimer;
    private LocalDateTime createdAt;
}

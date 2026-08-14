package com.taxease.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIChatRequest {

    private String conversationUuid;

    private String calculationUuid;

    private String financialYear;

    @NotBlank(message = "Message prompt cannot be empty")
    private String message;
}

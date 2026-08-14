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
public class AIConversationSummaryResponse {

    private String uuid;
    private String title;
    private int messageCount;
    private LocalDateTime lastMessageAt;
    private LocalDateTime createdAt;
}

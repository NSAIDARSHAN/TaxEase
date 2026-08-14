package com.taxease.dto.response;

import com.taxease.entity.enums.MessageRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AIMessageDTO {

    private MessageRole senderRole;
    private String content;
    private int sequenceNumber;
    private LocalDateTime createdAt;
}

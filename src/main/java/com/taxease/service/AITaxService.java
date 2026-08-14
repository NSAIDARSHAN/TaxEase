package com.taxease.service;

import com.taxease.dto.request.AIChatRequest;
import com.taxease.dto.response.AIConversationDetailResponse;
import com.taxease.dto.response.AIConversationSummaryResponse;
import com.taxease.dto.response.AIExplanationResponse;
import com.taxease.security.UserPrincipal;

import java.util.List;

/**
 * Service interface for AI-Assisted Tax Explanation & Advisory Chat.
 */
public interface AITaxService {

    AIExplanationResponse askQuestion(AIChatRequest request, UserPrincipal principal);

    AIExplanationResponse explainCalculation(String calculationUuid, UserPrincipal principal);

    List<AIConversationSummaryResponse> getUserConversations(UserPrincipal principal);

    AIConversationDetailResponse getConversationDetails(String conversationUuid, UserPrincipal principal);

    void deleteConversation(String conversationUuid, UserPrincipal principal);
}

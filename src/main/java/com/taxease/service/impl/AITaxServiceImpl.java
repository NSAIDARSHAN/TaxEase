package com.taxease.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taxease.ai.AITaxClient;
import com.taxease.dto.request.AIChatRequest;
import com.taxease.dto.response.*;
import com.taxease.entity.*;
import com.taxease.entity.enums.MessageRole;
import com.taxease.exception.ResourceNotFoundException;
import com.taxease.repository.*;
import com.taxease.security.ResourceOwnershipGuard;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AITaxService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AITaxServiceImpl implements AITaxService {

    private final AIConversationRepository conversationRepository;
    private final AIMessageRepository messageRepository;
    private final TaxCalculationRepository calculationRepository;
    private final UserRepository userRepository;
    private final AITaxClient aiTaxClient;
    private final ResourceOwnershipGuard ownershipGuard;
    private final ObjectMapper objectMapper;

    private static final String DISCLAIMER_TEXT =
            "The TaxEase AI Assistant provides educational explanations strictly grounded in the verified Java tax calculation engine. It does not provide certified legal or chartered tax advice.";

    @Override
    @Transactional
    public AIExplanationResponse askQuestion(AIChatRequest request, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AIConversation conversation;
        if (request.getConversationUuid() != null && !request.getConversationUuid().isBlank()) {
            conversation = conversationRepository.findByUuidAndUser(request.getConversationUuid().trim(), user)
                    .orElseGet(() -> createNewConversation(user, request));
        } else {
            conversation = createNewConversation(user, request);
        }

        // Attach Calculation Context if requested
        TaxCalculation calc = null;
        String contextJson = conversation.getContextJson();
        if (request.getCalculationUuid() != null && !request.getCalculationUuid().isBlank()) {
            calc = calculationRepository.findByUuid(request.getCalculationUuid().trim()).orElse(null);
            if (calc != null) {
                ownershipGuard.verifyUserOwnership(calc.getUser().getId(), principal);
                conversation.setTaxCalculation(calc);
                contextJson = serializeCalculationContext(calc);
                conversation.setContextJson(contextJson);
            }
        }

        // 1. Record User Message
        int nextSeq = conversation.getMessages().size() + 1;
        AIMessage userMsg = AIMessage.builder()
                .conversation(conversation)
                .senderRole(MessageRole.USER)
                .content(request.getMessage().trim())
                .sequenceNumber(nextSeq++)
                .tokensUsed(estimateTokens(request.getMessage()))
                .build();
        conversation.addMessage(userMsg);

        // 2. Build Grounded Explanation via AI Client
        String systemPrompt = "You are the TaxEase AI Tax Assistant. You explain Indian tax rules (FY 2024-25 / AY 2025-26) and verified calculations produced by the deterministic Java engine. Never calculate taxes independently. Always ground your answers in the provided context.";
        String reply = aiTaxClient.generateTaxExplanation(systemPrompt, contextJson, request.getMessage().trim());

        // 3. Record Assistant Message
        AIMessage assistantMsg = AIMessage.builder()
                .conversation(conversation)
                .senderRole(MessageRole.ASSISTANT)
                .content(reply)
                .sequenceNumber(nextSeq)
                .tokensUsed(estimateTokens(reply))
                .build();
        conversation.addMessage(assistantMsg);

        conversation.setTotalTokensUsed(conversation.getTotalTokensUsed() + userMsg.getTokensUsed() + assistantMsg.getTokensUsed());
        AIConversation saved = conversationRepository.save(conversation);

        return AIExplanationResponse.builder()
                .conversationUuid(saved.getUuid())
                .reply(reply)
                .calculationReferenceUuid(calc != null ? calc.getUuid() : null)
                .disclaimer(DISCLAIMER_TEXT)
                .createdAt(LocalDateTime.now())
                .build();
    }

    @Override
    @Transactional
    public AIExplanationResponse explainCalculation(String calculationUuid, UserPrincipal principal) {
        TaxCalculation calc = calculationRepository.findByUuid(calculationUuid)
                .orElseThrow(() -> new ResourceNotFoundException("Tax calculation not found: " + calculationUuid));

        ownershipGuard.verifyUserOwnership(calc.getUser().getId(), principal);

        AIChatRequest req = AIChatRequest.builder()
                .calculationUuid(calculationUuid)
                .financialYear(calc.getFinancialYear().getYearCode())
                .message("Explain my tax calculation breakdown and the applied tax rules.")
                .build();

        return askQuestion(req, principal);
    }

    @Override
    @Transactional(readOnly = true)
    public List<AIConversationSummaryResponse> getUserConversations(UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return conversationRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(c -> AIConversationSummaryResponse.builder()
                        .uuid(c.getUuid())
                        .title(c.getTitle())
                        .messageCount(c.getMessages().size())
                        .lastMessageAt(c.getUpdatedAt())
                        .createdAt(c.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public AIConversationDetailResponse getConversationDetails(String conversationUuid, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AIConversation conversation = conversationRepository.findByUuidAndUser(conversationUuid, user)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation session not found"));

        List<AIMessageDTO> messageDTOs = messageRepository.findByConversationOrderBySequenceNumberAsc(conversation).stream()
                .map(m -> AIMessageDTO.builder()
                        .senderRole(m.getSenderRole())
                        .content(m.getContent())
                        .sequenceNumber(m.getSequenceNumber())
                        .createdAt(m.getCreatedAt())
                        .build())
                .collect(Collectors.toList());

        return AIConversationDetailResponse.builder()
                .uuid(conversation.getUuid())
                .title(conversation.getTitle())
                .calculationReferenceUuid(conversation.getTaxCalculation() != null ? conversation.getTaxCalculation().getUuid() : null)
                .financialYear(conversation.getTaxCalculation() != null ? conversation.getTaxCalculation().getFinancialYear().getYearCode() : null)
                .createdAt(conversation.getCreatedAt())
                .messages(messageDTOs)
                .build();
    }

    @Override
    @Transactional
    public void deleteConversation(String conversationUuid, UserPrincipal principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        AIConversation conversation = conversationRepository.findByUuidAndUser(conversationUuid, user)
                .orElseThrow(() -> new ResourceNotFoundException("Conversation session not found"));

        conversationRepository.delete(conversation);
    }

    private AIConversation createNewConversation(User user, AIChatRequest req) {
        String title = req.getMessage().length() > 50 ? req.getMessage().substring(0, 47) + "..." : req.getMessage();
        return AIConversation.builder()
                .uuid(UUID.randomUUID().toString())
                .user(user)
                .title(title)
                .totalTokensUsed(0)
                .build();
    }

    private String serializeCalculationContext(TaxCalculation calc) {
        try {
            return objectMapper.writeValueAsString(calc);
        } catch (Exception e) {
            log.warn("Failed to serialize calc context: {}", e.getMessage());
            return "{}";
        }
    }

    private int estimateTokens(String text) {
        if (text == null) return 0;
        return (int) Math.ceil(text.length() / 4.0);
    }
}

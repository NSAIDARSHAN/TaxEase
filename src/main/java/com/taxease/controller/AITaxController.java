package com.taxease.controller;

import com.taxease.dto.request.AIChatRequest;
import com.taxease.dto.response.AIConversationDetailResponse;
import com.taxease.dto.response.AIConversationSummaryResponse;
import com.taxease.dto.response.AIExplanationResponse;
import com.taxease.dto.response.ApiResponse;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AITaxService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/ai", "/api/ai"})
@RequiredArgsConstructor
public class AITaxController {

    private final AITaxService aiTaxService;

    @PostMapping("/chat")
    public ResponseEntity<ApiResponse<AIExplanationResponse>> chat(
            @Valid @RequestBody AIChatRequest request,
            @AuthenticationPrincipal UserPrincipal principal) {
        AIExplanationResponse response = aiTaxService.askQuestion(request, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "AI explanation generated successfully"));
    }

    @PostMapping("/explain/calculation/{uuid}")
    public ResponseEntity<ApiResponse<AIExplanationResponse>> explainCalculation(
            @PathVariable String uuid,
            @AuthenticationPrincipal UserPrincipal principal) {
        AIExplanationResponse response = aiTaxService.explainCalculation(uuid, principal);
        return ResponseEntity.ok(ApiResponse.success(response, "Verified calculation breakdown generated"));
    }

    @GetMapping("/conversations")
    public ResponseEntity<ApiResponse<List<AIConversationSummaryResponse>>> getConversations(
            @AuthenticationPrincipal UserPrincipal principal) {
        List<AIConversationSummaryResponse> list = aiTaxService.getUserConversations(principal);
        return ResponseEntity.ok(ApiResponse.success(list, "Conversations retrieved successfully"));
    }

    @GetMapping("/conversations/{uuid}")
    public ResponseEntity<ApiResponse<AIConversationDetailResponse>> getConversationDetails(
            @PathVariable String uuid,
            @AuthenticationPrincipal UserPrincipal principal) {
        AIConversationDetailResponse details = aiTaxService.getConversationDetails(uuid, principal);
        return ResponseEntity.ok(ApiResponse.success(details, "Conversation thread retrieved"));
    }

    @DeleteMapping("/conversations/{uuid}")
    public ResponseEntity<ApiResponse<Void>> deleteConversation(
            @PathVariable String uuid,
            @AuthenticationPrincipal UserPrincipal principal) {
        aiTaxService.deleteConversation(uuid, principal);
        return ResponseEntity.ok(ApiResponse.success(null, "Conversation thread deleted"));
    }
}

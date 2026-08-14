package com.taxease;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.request.AIChatRequest;
import com.taxease.dto.request.TaxCalculationRequest;
import com.taxease.dto.response.*;
import com.taxease.entity.*;
import com.taxease.entity.enums.RegimeType;
import com.taxease.entity.enums.UserRoleType;
import com.taxease.repository.*;
import com.taxease.security.UserPrincipal;
import com.taxease.service.AITaxService;
import com.taxease.service.TaxCalculationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
public class AITaxServiceTest {

    @Autowired
    private AITaxService aiTaxService;

    @Autowired
    private TaxCalculationService taxCalculationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private FinancialYearRepository financialYearRepository;

    private User testUser;
    private UserPrincipal principal;
    private FinancialYear fy202425;

    @BeforeEach
    void setUp() {
        fy202425 = financialYearRepository.findByYearCode("2024-25").orElseGet(() ->
                financialYearRepository.save(FinancialYear.builder()
                        .yearCode("2024-25")
                        .assessmentYear("2025-26")
                        .startDate(java.time.LocalDate.of(2024, 4, 1))
                        .endDate(java.time.LocalDate.of(2025, 3, 31))
                        .isCurrent(true)
                        .isFilingActive(true)
                        .build())
        );

        testUser = userRepository.save(User.builder()
                .email("ai.test." + System.currentTimeMillis() + "@taxease.com")
                .passwordHash("$2a$12$dummyHash")
                .fullName("Ananya Sharma")
                .role(UserRoleType.USER)
                .build());

        principal = UserPrincipal.create(testUser);
    }

    @Test
    @DisplayName("AI Chat explains tax concepts and persists conversation history")
    void testAIChatConceptExplanation() {
        AIChatRequest req = AIChatRequest.builder()
                .financialYear("2024-25")
                .message("How is HRA exemption calculated under Section 10(13A)?")
                .build();

        AIExplanationResponse response = aiTaxService.askQuestion(req, principal);

        assertThat(response).isNotNull();
        assertThat(response.getConversationUuid()).isNotBlank();
        assertThat(response.getReply()).contains("Section 10(13A) House Rent Allowance");
        assertThat(response.getDisclaimer()).contains("Java tax calculation engine");

        // Verify conversation history is saved
        List<AIConversationSummaryResponse> convs = aiTaxService.getUserConversations(principal);
        assertThat(convs).hasSize(1);
        assertThat(convs.get(0).getUuid()).isEqualTo(response.getConversationUuid());

        // Verify detailed messages thread
        AIConversationDetailResponse details = aiTaxService.getConversationDetails(response.getConversationUuid(), principal);
        assertThat(details.getMessages()).hasSize(2); // 1 User + 1 Assistant
        assertThat(details.getMessages().get(0).getContent()).isEqualTo("How is HRA exemption calculated under Section 10(13A)?");
        assertThat(details.getMessages().get(1).getContent()).contains("Section 10(13A)");
    }

    @Test
    @DisplayName("AI Chat explains verified calculation numbers computed by the Java engine")
    void testAIExplainsVerifiedCalculation() {
        // 1. Calculate Tax in Java Engine
        TaxCalculationRequest calcReq = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .ageCategory(AgeCategory.GENERAL)
                .grossSalary(new BigDecimal("1000000.00"))
                .saveCalculation(true)
                .build();

        TaxCalculationResult calcResult = taxCalculationService.calculateAndSaveTax(calcReq, principal);
        assertThat(calcResult).isNotNull();

        // 2. Ask AI to explain this verified calculation
        AIChatRequest chatReq = AIChatRequest.builder()
                .calculationUuid(calcResult.getCalculationReferenceUuid())
                .financialYear("2024-25")
                .message("Explain my tax calculation breakdown")
                .build();

        AIExplanationResponse aiResponse = aiTaxService.askQuestion(chatReq, principal);
        assertThat(aiResponse).isNotNull();
        assertThat(aiResponse.getReply()).contains("Gross Total Income");
        assertThat(aiResponse.getReply()).contains("Standard Deduction (Sec 16(ia))");
    }

    @Test
    @DisplayName("1-Click calculation explanation endpoint works seamlessly")
    void testExplainCalculationEndpoint() {
        TaxCalculationRequest calcReq = TaxCalculationRequest.builder()
                .financialYear("2024-25")
                .regime(RegimeType.NEW_REGIME)
                .grossSalary(new BigDecimal("800000.00"))
                .saveCalculation(true)
                .build();

        TaxCalculationResult calcResult = taxCalculationService.calculateAndSaveTax(calcReq, principal);

        AIExplanationResponse response = aiTaxService.explainCalculation(calcResult.getCalculationReferenceUuid(), principal);
        assertThat(response).isNotNull();
        assertThat(response.getReply()).isNotBlank();
        assertThat(response.getConversationUuid()).isNotBlank();
    }
}

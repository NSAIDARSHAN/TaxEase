package com.taxease.ai;

/**
 * Service Abstraction for the AI Tax Assistant Provider.
 * Allows swapping between Gemini, OpenAI, Azure OpenAI, or Local Grounded Explainer.
 */
public interface AITaxClient {

    /**
     * Generates a natural-language tax explanation grounded strictly in the verified context.
     *
     * @param systemPrompt Instructions, role constraints, and statutory boundaries
     * @param verifiedTaxContextJson Immutable JSON representation of verified tax engine calculations
     * @param userQuestion The user's query or explanation prompt
     * @return Grounded, non-hallucinatory explanation
     */
    String generateTaxExplanation(String systemPrompt, String verifiedTaxContextJson, String userQuestion);
}

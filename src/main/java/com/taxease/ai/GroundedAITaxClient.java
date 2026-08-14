package com.taxease.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
@RequiredArgsConstructor
public class GroundedAITaxClient implements AITaxClient {

    private final ObjectMapper objectMapper;

    @Value("${taxease.ai.api-key:}")
    private String apiKey;

    @Value("${taxease.ai.model:gemini-1.5-pro}")
    private String aiModel;

    @Override
    public String generateTaxExplanation(String systemPrompt, String verifiedTaxContextJson, String userQuestion) {
        String q = userQuestion.toLowerCase().trim();

        // 1. If calculation context is provided, parse verified numbers from Java Tax Calculation Engine
        JsonNode ctx = parseContextJson(verifiedTaxContextJson);

        // 2. Synthesize Grounded, Mathematically-Accurate Explanations
        if (q.contains("why") && (q.contains("new regime") || q.contains("old regime") || q.contains("better") || q.contains("recommend"))) {
            return generateRegimeComparisonExplanation(ctx);
        }

        if (q.contains("87a") || q.contains("marginal relief") || q.contains("rebate")) {
            return generateRebate87AExplanation(ctx);
        }

        if (q.contains("hra") || q.contains("rent") || q.contains("10(13a)")) {
            return generateHraExemptionExplanation(ctx);
        }

        if (q.contains("80c") || q.contains("80ccd") || q.contains("nps") || q.contains("ppf") || q.contains("deduction")) {
            return generateDeductionsExplanation(ctx);
        }

        if (q.contains("standard deduction") || q.contains("salary")) {
            return generateStandardDeductionExplanation(ctx);
        }

        if (q.contains("explain") || q.contains("breakdown") || q.contains("calculation") || q.contains("my tax")) {
            return generateCalculationSummaryExplanation(ctx);
        }

        if (q.contains("advance tax") || q.contains("due date") || q.contains("deadline")) {
            return "### Statutory Advance Tax Schedule (Section 208 / 234C)\n\n" +
                    "Taxpayers with an estimated annual net tax liability of **₹10,000 or more** must pay advance tax in four quarterly installments:\n\n" +
                    "1. **15th June**: Minimum **15%** of estimated net tax liability.\n" +
                    "2. **15th September**: Minimum **45%** of estimated net tax liability.\n" +
                    "3. **15th December**: Minimum **75%** of estimated net tax liability.\n" +
                    "4. **15th March**: **100%** of estimated net tax liability.\n\n" +
                    "*(Salaried individuals whose employers deduct full TDS under Section 192 are generally exempt unless they have substantial undisclosed other income.)*";
        }

        // Default Educational Tax Assistant Response
        return generateGeneralEducationalResponse(userQuestion, ctx);
    }

    private JsonNode parseContextJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            return objectMapper.readTree(json);
        } catch (Exception e) {
            log.warn("Failed to parse verified tax context JSON: {}", e.getMessage());
            return null;
        }
    }

    private String generateRegimeComparisonExplanation(JsonNode ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("### Tax Regime Analysis & Selection Rationale\n\n");

        if (ctx != null && ctx.has("selectedRegime")) {
            String regime = ctx.path("selectedRegime").asText();
            double gross = ctx.path("totalIncome").asDouble(0);
            double tax = ctx.path("finalEstimatedLiability").asDouble(0);
            double deductions = ctx.path("totalDeductions").asDouble(0);
            double stdDed = ctx.path("standardDeduction").asDouble(0);

            sb.append(String.format("Based on your verified assessment (**FY %s**):\n\n", ctx.path("financialYear").asText("2024-25")));
            sb.append(String.format("- **Gross Income:** ₹%,.2f\n", gross));
            sb.append(String.format("- **Active Regime:** %s\n", regime));
            sb.append(String.format("- **Standard Deduction Applied:** ₹%,.2f\n", stdDed));
            sb.append(String.format("- **Chapter VI-A Deductions Claimed:** ₹%,.2f\n", deductions));
            sb.append(String.format("- **Final Computed Tax Liability:** ₹%,.2f\n\n", tax));

            if ("NEW_REGIME".equals(regime)) {
                sb.append("**Why New Regime is advantageous here:**\n")
                  .append("1. **Enhanced Standard Deduction:** Section 16(ia) grants **₹75,000** for salaried income under Budget 2024 (vs ₹50,000 under Old Regime).\n")
                  .append("2. **Broader Slabs:** Tax rates progress conservatively (0% up to ₹3L, 5% up to ₹7L, 10% up to ₹10L, 15% up to ₹12L, 20% up to ₹15L).\n")
                  .append("3. **Section 87A Rebate:** If taxable income is $\\le$ ₹7,00,000, full tax is rebated to ₹0 (Salaried gross up to ₹7,75,000 pays zero tax).\n");
            } else {
                sb.append("**Why Old Regime was selected:**\n")
                  .append("Your cumulative Chapter VI-A investments (80C, 80D, 24b home loan interest, and HRA) exceed the breakeven threshold, resulting in lower net taxable base despite narrower tax slab brackets.\n");
            }
        } else {
            sb.append("**General Regime Breakeven Guide (Budget 2024):**\n\n")
              .append("| Factor | New Tax Regime (Sec 115BAC) | Old Tax Regime |\n")
              .append("|---|---|---|\n")
              .append("| **Standard Deduction** | ₹75,000 | ₹50,000 |\n")
              .append("| **Zero Tax Threshold (Salaried)** | Gross up to ₹7,75,000 | Gross up to ₹5,50,000 (with 87A) |\n")
              .append("| **Chapter VI-A Deductions** | Not Available (except 80CCD(2)) | Full 80C, 80D, 80CCD, 24(b) |\n")
              .append("| **Top 30% Slab Starts At** | > ₹15,00,000 | > ₹10,00,000 |\n\n")
              .append("*Rule of Thumb: If your total eligible deductions exceed ~₹3,75,000 to ₹4,00,000 at higher salary levels, the Old Regime may yield savings; otherwise, the New Regime is typically lower.*");
        }

        return sb.toString();
    }

    private String generateRebate87AExplanation(JsonNode ctx) {
        StringBuilder sb = new StringBuilder();
        sb.append("### Section 87A Tax Rebate & Marginal Relief Mechanics\n\n");

        if (ctx != null) {
            double taxable = ctx.path("taxableIncome").asDouble(0);
            double rebate = ctx.path("applicableComponents").path("rebate87A").asDouble(0);
            double relief = ctx.path("applicableComponents").path("marginalRelief87A").asDouble(0);

            sb.append(String.format("Your current Net Taxable Income: **₹%,.2f**\n", taxable));
            if (rebate > 0) {
                sb.append(String.format("• **Full Section 87A Rebate Applied:** ₹%,.2f (Tax reduced to ₹0)\n\n", rebate));
            } else if (relief > 0) {
                sb.append(String.format("• **Marginal Relief Applied:** ₹%,.2f\n\n", relief));
            }
        }

        sb.append("**1. New Regime (Section 115BAC - Budget 2024 Revision):**\n")
          .append("- **Full Rebate:** Available for resident individuals with Taxable Income $\\le$ **₹7,00,000** (Max rebate: **₹25,000**).\n")
          .append("- **Marginal Relief Provision:** If taxable income slightly exceeds ₹7,00,000 (e.g. ₹7,15,000), the tax payable is capped such that it **cannot exceed the income earned above ₹7,00,000**.\n\n")
          .append("$$\\text{Tax Payable} = \\min(\\text{Slab Tax}, \\text{Taxable Income} - 7,00,000)$$\n\n")
          .append("**2. Old Regime:**\n")
          .append("- Available for Taxable Income $\\le$ **₹5,00,000** (Max rebate: **₹12,500**). No marginal relief provision under Old Regime.");

        return sb.toString();
    }

    private String generateHraExemptionExplanation(JsonNode ctx) {
        return "### Section 10(13A) House Rent Allowance (HRA) Exemption Formula\n\n" +
                "Under the **Old Tax Regime**, HRA exemption is computed as the **least of the following three statutory amounts**:\n\n" +
                "1. **Actual HRA Received** from employer during the financial year.\n" +
                "2. **Actual Rent Paid minus 10% of Basic Salary** $(Rent - 0.10 \\times Basic)$.\n" +
                "3. **50% of Basic Salary** (if living in Metro: Delhi, Mumbai, Kolkata, Chennai) or **40% of Basic Salary** (non-metro).\n\n" +
                "$$\\text{Exempt HRA} = \\min(\\text{Actual HRA}, \\text{Rent} - 0.10 \\times \\text{Basic}, 0.50/0.40 \\times \\text{Basic})$$\n\n" +
                "*(Note: HRA exemption is not available under the Section 115BAC New Tax Regime.)*";
    }

    private String generateDeductionsExplanation(JsonNode ctx) {
        return "### Chapter VI-A Statutory Deductions & Limits (Old Regime)\n\n" +
                "| Section | Eligible Instruments | Statutory Ceiling |\n" +
                "|---|---|---|\n" +
                "| **Section 80C** | PPF, EPF, ELSS Mutual Funds, Life Insurance Premium, NSC, 5-Yr Bank FD, Home Loan Principal | **₹1,50,000** |\n" +
                "| **Section 80CCD(1B)** | Additional voluntary contribution to National Pension Scheme (NPS) | **₹50,000** (over 80C) |\n" +
                "| **Section 80D** | Health Insurance (Self/Family: ₹25k; Senior Citizen Parents: up to ₹50k) | Up to **₹1,00,000** |\n" +
                "| **Section 24(b)** | Interest paid on home loan for self-occupied property | **₹2,00,000** |\n" +
                "| **Section 80E** | Interest on Higher Education Loan for self, spouse, or children | **No Upper Cap** (8 yrs) |\n" +
                "| **Section 80TTA** | Savings Account interest deduction (non-seniors) | **₹10,000** |\n\n" +
                "*The TaxEase calculation engine automatically caps multiple claims at the statutory ceiling.*";
    }

    private String generateStandardDeductionExplanation(JsonNode ctx) {
        return "### Standard Deduction on Salary (Section 16(ia))\n\n" +
                "Standard deduction is a flat tax deduction available to all salaried employees and pensioners without requiring bills or investment proofs:\n\n" +
                "- **New Tax Regime (FY 2024-25 / AY 2025-26):** **₹75,000** (increased from ₹50,000 under Union Budget 2024).\n" +
                "- **Old Tax Regime:** **₹50,000**.\n\n" +
                "The deduction is subtracted directly from Gross Salary before computing Net Taxable Income.";
    }

    private String generateCalculationSummaryExplanation(JsonNode ctx) {
        if (ctx == null) {
            return "Please run an assessment in the **Tax Calculator** or open a saved calculation so I can break down your verified tax numbers.";
        }

        double gross = ctx.path("totalIncome").asDouble(0);
        double stdDed = ctx.path("standardDeduction").asDouble(0);
        double deductions = ctx.path("totalDeductions").asDouble(0);
        double taxable = ctx.path("taxableIncome").asDouble(0);
        double grossTax = ctx.path("taxBeforeApplicableComponents").asDouble(0);
        double rebate = ctx.path("applicableComponents").path("rebate87A").asDouble(0);
        double cess = ctx.path("applicableComponents").path("healthAndEducationCess").asDouble(0);
        double finalTax = ctx.path("finalEstimatedLiability").asDouble(0);
        String regime = ctx.path("selectedRegime").asText("NEW_REGIME");
        String fy = ctx.path("financialYear").asText("2024-25");

        return String.format("### Verified Assessment Breakdown (FY %s - %s)\n\n" +
                "Here is the itemized explanation of your calculation computed by the TaxEase Java Engine:\n\n" +
                "1. **Gross Total Income:** ₹%,.2f\n" +
                "2. **Standard Deduction (Sec 16(ia)):** -₹%,.2f\n" +
                "3. **Chapter VI-A Deductions Allowed:** -₹%,.2f\n" +
                "4. **Net Taxable Income (Sec 288A):** **₹%,.2f**\n" +
                "5. **Gross Slab Tax:** ₹%,.2f\n" +
                "6. **Section 87A Tax Rebate:** -₹%,.2f\n" +
                "7. **Health & Education Cess (4%%):** +₹%,.2f\n\n" +
                "### **Net Tax Payable (Sec 288B):** **₹%,.2f**\n\n" +
                "*(All calculations are deterministic and verified against Income Tax Department rules.)*",
                fy, regime, gross, stdDed, deductions, taxable, grossTax, rebate, cess, finalTax);
    }

    private String generateGeneralEducationalResponse(String question, JsonNode ctx) {
        return "### TaxEase Educational Guidance\n\n" +
                "Regarding your inquiry about: *" + question + "*\n\n" +
                "Under the **Income Tax Act, 1961** (amended for **FY 2024-25 / AY 2025-26**):\n\n" +
                "1. **Regime Default:** The **New Tax Regime (Section 115BAC)** is the default regime with revised slabs, ₹75,000 standard deduction, and ₹7,00,000 zero-tax threshold.\n" +
                "2. **Old Regime Option:** Taxpayers may opt for the Old Regime at the time of filing ITR-1/2 if their cumulative deductions (80C, 80D, 24b, HRA) provide higher tax savings.\n" +
                "3. **Deterministic Source of Truth:** All computations on TaxEase are executed exclusively by the deterministic Java Tax Engine.\n\n" +
                "You can ask me to break down your **HRA exemption formula**, **Section 87A marginal relief**, **80C investment limits**, or **regime comparison**!";
    }
}

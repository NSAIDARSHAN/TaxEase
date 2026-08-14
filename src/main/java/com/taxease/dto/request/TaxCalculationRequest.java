package com.taxease.dto.request;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.entity.enums.RegimeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Request payload for calculating income tax liability.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxCalculationRequest {

    @NotBlank(message = "Financial year is required (e.g. 2024-25)")
    private String financialYear;

    @NotNull(message = "Tax regime is required (NEW_REGIME or OLD_REGIME)")
    private RegimeType regime;

    @Builder.Default
    private AgeCategory ageCategory = AgeCategory.GENERAL;

    // Income Heads
    @PositiveOrZero(message = "Gross salary must be zero or positive")
    @Builder.Default
    private BigDecimal grossSalary = BigDecimal.ZERO;

    @PositiveOrZero(message = "Basic salary must be zero or positive")
    @Builder.Default
    private BigDecimal basicSalary = BigDecimal.ZERO;

    @PositiveOrZero(message = "HRA received must be zero or positive")
    @Builder.Default
    private BigDecimal hraReceived = BigDecimal.ZERO;

    @PositiveOrZero(message = "Rent paid must be zero or positive")
    @Builder.Default
    private BigDecimal rentPaid = BigDecimal.ZERO;

    @Builder.Default
    private boolean isMetroCity = false;

    @PositiveOrZero(message = "Income from other sources must be zero or positive")
    @Builder.Default
    private BigDecimal incomeFromOtherSources = BigDecimal.ZERO;

    @PositiveOrZero(message = "Savings interest income must be zero or positive")
    @Builder.Default
    private BigDecimal savingsInterestIncome = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal housePropertyIncomeLoss = BigDecimal.ZERO; // Can be negative for rental loss

    @PositiveOrZero(message = "Short term capital gains must be zero or positive")
    @Builder.Default
    private BigDecimal shortTermCapitalGains = BigDecimal.ZERO;

    @PositiveOrZero(message = "Long term capital gains must be zero or positive")
    @Builder.Default
    private BigDecimal longTermCapitalGains = BigDecimal.ZERO;

    // Chapter VI-A Deductions
    @PositiveOrZero(message = "Section 80C amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80C = BigDecimal.ZERO;

    @PositiveOrZero(message = "Section 80CCD(1B) amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80CCD1B = BigDecimal.ZERO;

    @PositiveOrZero(message = "Section 80D amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80D = BigDecimal.ZERO;

    @PositiveOrZero(message = "Section 80D Parents amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80DParents = BigDecimal.ZERO;

    @Builder.Default
    private boolean isParentsSeniorCitizen = false;

    @PositiveOrZero(message = "Section 80E amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80E = BigDecimal.ZERO;

    @PositiveOrZero(message = "Section 80G amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80G = BigDecimal.ZERO;

    @PositiveOrZero(message = "Section 80TTA amount must be zero or positive")
    @Builder.Default
    private BigDecimal section80TTA = BigDecimal.ZERO;

    @PositiveOrZero(message = "Home loan interest (Section 24b) must be zero or positive")
    @Builder.Default
    private BigDecimal homeLoanInterest24B = BigDecimal.ZERO;

    @Builder.Default
    private boolean saveCalculation = true;

    @Size(max = 500, message = "Notes must not exceed 500 characters")
    private String notes;
}

package com.taxease.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentExtractionActionRequest {

    @NotBlank(message = "Action is required (ACCEPT, EDIT, REJECT)")
    private String action; // ACCEPT, EDIT, REJECT

    private String recordType; // INCOME or DEDUCTION

    private String category;

    private BigDecimal amount;

    private String financialYear;

    private String sourceOrIssuer;

    private String description;
}

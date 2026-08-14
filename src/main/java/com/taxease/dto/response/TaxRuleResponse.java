package com.taxease.dto.response;

import com.taxease.entity.enums.RegimeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxRuleResponse {

    private Long id;
    private String financialYear;
    private RegimeType regimeType;
    private String ruleKey;
    private BigDecimal ruleValue;
    private String description;
    private boolean isActive;
}

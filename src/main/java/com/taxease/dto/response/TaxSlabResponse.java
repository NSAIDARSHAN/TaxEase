package com.taxease.dto.response;

import com.taxease.dto.enums.AgeCategory;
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
public class TaxSlabResponse {

    private Long id;
    private String financialYear;
    private RegimeType regimeType;
    private AgeCategory ageCategory;
    private BigDecimal fromAmount;
    private BigDecimal toAmount;
    private BigDecimal ratePercentage;
    private int displayOrder;
    private boolean isActive;
}

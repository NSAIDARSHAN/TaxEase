package com.taxease.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Income Category Response DTO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IncomeCategoryResponse {

    private Long id;
    private String categoryCode;
    private String categoryName;
    private String description;
    private boolean isTaxable;
    private int displayOrder;
}

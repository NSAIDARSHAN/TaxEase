package com.taxease.dto.response;

import com.taxease.entity.enums.RegimeType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TaxRegimeResponse {

    private Long id;
    private RegimeType regimeCode;
    private String name;
    private String description;
    private boolean isActive;
}

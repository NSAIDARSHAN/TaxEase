package com.taxease.entity;

import com.taxease.entity.enums.ApplicableRegime;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Deduction Category Entity representing Chapter VI-A and Section 24 tax relief categories.
 */
@Entity
@Table(name = "deduction_categories", uniqueConstraints = {
        @UniqueConstraint(name = "uk_deduction_categories_code", columnNames = {"section_code"})
}, indexes = {
        @Index(name = "idx_deduction_categories_code", columnList = "section_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeductionCategory extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "section_code", length = 50, nullable = false, unique = true)
    private String sectionCode; // e.g. SEC_80C, SEC_80CCD_1B, SEC_80D_SELF, SEC_80D_PARENTS, SEC_24B, SEC_80TTA

    @Column(name = "section_name", length = 150, nullable = false)
    private String sectionName;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "max_limit", precision = 14, scale = 2)
    private BigDecimal maxLimit; // e.g. 150000.00 for 80C, 50000.00 for 80CCD(1B), 200000.00 for 24(b)

    @Enumerated(EnumType.STRING)
    @Column(name = "applicable_regime", length = 20, nullable = false)
    @Builder.Default
    private ApplicableRegime applicableRegime = ApplicableRegime.OLD_ONLY;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 1;
}

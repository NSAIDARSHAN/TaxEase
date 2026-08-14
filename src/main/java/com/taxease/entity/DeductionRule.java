package com.taxease.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Deduction Rule Entity for configuring statutory deduction limits and regime eligibility per Financial Year.
 * Enables dynamic tax rule updates without modifying Java source code.
 */
@Entity
@Table(name = "deduction_rules", indexes = {
        @Index(name = "idx_deduction_rules_fy_regime", columnList = "financial_year_id, tax_regime_id"),
        @Index(name = "idx_deduction_rules_section", columnList = "financial_year_id, section_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeductionRule extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "financial_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_deduction_rules_fy"))
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "tax_regime_id", foreignKey = @ForeignKey(name = "fk_deduction_rules_regime"))
    private TaxRegime taxRegime; // Nullable if applies to all regimes

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "deduction_category_id", nullable = false, foreignKey = @ForeignKey(name = "fk_deduction_rules_category"))
    private DeductionCategory deductionCategory;

    @Column(name = "section_code", length = 50, nullable = false)
    private String sectionCode; // e.g. "SEC_80C", "SEC_80CCD_1B", "SEC_80D_SELF", "SEC_24B"

    @Column(name = "max_limit", precision = 14, scale = 2)
    private BigDecimal maxLimit; // NULL if uncapped (e.g. 80E)

    @Column(name = "is_allowed_in_regime", nullable = false)
    @Builder.Default
    private boolean isAllowedInRegime = true;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 1;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}

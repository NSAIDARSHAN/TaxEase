package com.taxease.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Tax Rule Entity configuring statutory limits, deductions, rebates, and rates.
 */
@Entity
@Table(name = "tax_rules", indexes = {
        @Index(name = "idx_tax_rules_lookup", columnList = "financial_year_id, tax_regime_id, rule_key")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxRule extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "financial_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tax_rules_fy"))
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "tax_regime_id", foreignKey = @ForeignKey(name = "fk_tax_rules_regime"))
    private TaxRegime taxRegime; // Nullable if applies universally

    @Column(name = "rule_key", length = 100, nullable = false)
    private String ruleKey; // e.g. "STANDARD_DEDUCTION_SALARY", "SEC_87A_INCOME_LIMIT", "CESS_RATE_PERCENTAGE"

    @Column(name = "rule_value", precision = 14, scale = 2, nullable = false)
    private BigDecimal ruleValue;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}

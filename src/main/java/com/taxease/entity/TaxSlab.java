package com.taxease.entity;

import com.taxease.dto.enums.AgeCategory;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Tax Slab Entity defining income thresholds and progressive tax rates.
 */
@Entity
@Table(name = "tax_slabs", indexes = {
        @Index(name = "idx_tax_slabs_lookup", columnList = "financial_year_id, tax_regime_id, age_category")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxSlab extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "financial_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tax_slabs_fy"))
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tax_regime_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tax_slabs_regime"))
    private TaxRegime taxRegime;

    @Enumerated(EnumType.STRING)
    @Column(name = "age_category", length = 20, nullable = false)
    @Builder.Default
    private AgeCategory ageCategory = AgeCategory.GENERAL;

    @Column(name = "from_amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal fromAmount;

    @Column(name = "to_amount", precision = 14, scale = 2)
    private BigDecimal toAmount; // NULL for upper bound (e.g. Above 15,00,000)

    @Column(name = "rate_percentage", precision = 5, scale = 2, nullable = false)
    private BigDecimal ratePercentage;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 1;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}

package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Itemized Calculation Line Item for full auditability and visual breakdown rendering.
 */
@Entity
@Table(name = "tax_calculation_details", indexes = {
        @Index(name = "idx_calc_detail_calc", columnList = "tax_calculation_id"),
        @Index(name = "idx_calc_detail_comp", columnList = "tax_component_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxCalculationDetail extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tax_calculation_id", nullable = false, foreignKey = @ForeignKey(name = "fk_calc_detail_calc"))
    @JsonBackReference
    private TaxCalculation taxCalculation;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tax_component_id", nullable = false, foreignKey = @ForeignKey(name = "fk_calc_detail_comp"))
    private TaxComponent taxComponent;

    @Column(name = "item_description", length = 255, nullable = false)
    private String itemDescription; // e.g. "Tax on ₹3,00,001 to ₹7,00,000 @ 5%"

    @Column(name = "amount", precision = 14, scale = 2, nullable = false)
    private BigDecimal amount;

    @Column(name = "order_index", nullable = false)
    @Builder.Default
    private int orderIndex = 1;
}

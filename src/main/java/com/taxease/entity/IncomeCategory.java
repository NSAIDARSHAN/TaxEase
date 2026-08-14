package com.taxease.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Entity categorizing Heads of Income under Indian Tax Law.
 */
@Entity
@Table(name = "income_categories", uniqueConstraints = {
        @UniqueConstraint(name = "uk_income_categories_code", columnNames = {"category_code"})
}, indexes = {
        @Index(name = "idx_income_categories_code", columnList = "category_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncomeCategory extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "category_code", length = 50, nullable = false, unique = true)
    private String categoryCode; // e.g. SALARY, HOUSE_PROPERTY, CAPITAL_GAINS_STCG, CAPITAL_GAINS_LTCG, OTHER_SOURCES

    @Column(name = "category_name", length = 100, nullable = false)
    private String categoryName;

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "is_taxable", nullable = false)
    @Builder.Default
    private boolean isTaxable = true;

    @Column(name = "display_order", nullable = false)
    @Builder.Default
    private int displayOrder = 1;
}

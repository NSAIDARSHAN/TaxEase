package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Itemized Income entity tracking income streams per user per financial year.
 */
@Entity
@Table(name = "incomes", indexes = {
        @Index(name = "idx_incomes_user_fy", columnList = "user_id, financial_year_id"),
        @Index(name = "idx_incomes_category", columnList = "income_category_id"),
        @Index(name = "idx_incomes_date", columnList = "income_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Income extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_incomes_user"))
    @JsonIgnore
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "financial_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_incomes_fy"))
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "income_category_id", nullable = false, foreignKey = @ForeignKey(name = "fk_incomes_category"))
    private IncomeCategory incomeCategory;

    @Column(name = "source_name", length = 150, nullable = false)
    private String sourceName; // e.g. "Primary Employer Salary", "Fixed Deposit Interest"

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "income_date")
    private LocalDate incomeDate;

    @Column(name = "gross_amount", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal grossAmount = BigDecimal.ZERO;

    @Column(name = "exempt_amount", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal exemptAmount = BigDecimal.ZERO;

    @Column(name = "taxable_amount", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal taxableAmount = BigDecimal.ZERO;

    @Column(name = "notes", length = 500)
    private String notes;
}

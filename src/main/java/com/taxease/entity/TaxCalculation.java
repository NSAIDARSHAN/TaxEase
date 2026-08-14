package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Persisted Tax Calculation Assessment Entity storing verified results.
 */
@Entity
@Table(name = "tax_calculations", indexes = {
        @Index(name = "idx_tax_calc_user_fy", columnList = "user_id, financial_year_id"),
        @Index(name = "idx_tax_calc_uuid", columnList = "uuid", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxCalculation extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "uuid", length = 36, nullable = false, unique = true, updatable = false)
    @Builder.Default
    private String uuid = UUID.randomUUID().toString();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tax_calc_user"))
    @JsonIgnore
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "financial_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tax_calc_fy"))
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "tax_regime_id", nullable = false, foreignKey = @ForeignKey(name = "fk_tax_calc_regime"))
    private TaxRegime taxRegime;

    @Column(name = "gross_income", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal grossIncome = BigDecimal.ZERO;

    @Column(name = "total_exemptions", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalExemptions = BigDecimal.ZERO;

    @Column(name = "standard_deduction", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal standardDeduction = BigDecimal.ZERO;

    @Column(name = "total_deductions", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(name = "net_taxable_income", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal netTaxableIncome = BigDecimal.ZERO;

    @Column(name = "gross_tax", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal grossTax = BigDecimal.ZERO;

    @Column(name = "rebate_87a", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal rebate87A = BigDecimal.ZERO;

    @Column(name = "surcharge", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal surcharge = BigDecimal.ZERO;

    @Column(name = "cess", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal cess = BigDecimal.ZERO;

    @Column(name = "total_tax_payable", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal totalTaxPayable = BigDecimal.ZERO;

    @Column(name = "effective_tax_rate", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal effectiveTaxRate = BigDecimal.ZERO;

    @Column(name = "is_final_assessment", nullable = false)
    @Builder.Default
    private boolean isFinalAssessment = false;

    @Column(name = "notes", length = 500)
    private String notes;

    @OneToMany(mappedBy = "taxCalculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JsonManagedReference
    @Builder.Default
    private List<TaxCalculationDetail> calculationDetails = new ArrayList<>();

    public void addDetail(TaxCalculationDetail detail) {
        calculationDetails.add(detail);
        detail.setTaxCalculation(this);
    }

    public void removeDetail(TaxCalculationDetail detail) {
        calculationDetails.remove(detail);
        detail.setTaxCalculation(null);
    }
}

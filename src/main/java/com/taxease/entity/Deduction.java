package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.taxease.entity.enums.DeductionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Itemized Deduction entity tracking investment and exemption claims per user per FY.
 */
@Entity
@Table(name = "deductions", indexes = {
        @Index(name = "idx_deductions_user_fy", columnList = "user_id, financial_year_id"),
        @Index(name = "idx_deductions_category", columnList = "deduction_category_id"),
        @Index(name = "idx_deductions_status", columnList = "status")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Deduction extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, foreignKey = @ForeignKey(name = "fk_deductions_user"))
    @JsonIgnore
    private User user;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "financial_year_id", nullable = false, foreignKey = @ForeignKey(name = "fk_deductions_fy"))
    private FinancialYear financialYear;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "deduction_category_id", nullable = false, foreignKey = @ForeignKey(name = "fk_deductions_category"))
    private DeductionCategory deductionCategory;

    @Column(name = "investment_name", length = 150, nullable = false)
    private String investmentName; // e.g. "HDFC Life Insurance", "SBI PPF", "Home Loan Principal"

    @Column(name = "description", length = 255)
    private String description;

    @Column(name = "investment_date")
    private LocalDate investmentDate;

    @Column(name = "declared_amount", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal declaredAmount = BigDecimal.ZERO;

    @Column(name = "verified_amount", precision = 14, scale = 2)
    private BigDecimal verifiedAmount;

    @Column(name = "eligible_amount", precision = 14, scale = 2, nullable = false)
    @Builder.Default
    private BigDecimal eligibleAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 30, nullable = false)
    @Builder.Default
    private DeductionStatus status = DeductionStatus.DECLARED;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "proof_document_id", foreignKey = @ForeignKey(name = "fk_deductions_document"))
    private Document proofDocument;

    @Column(name = "notes", length = 500)
    private String notes;
}

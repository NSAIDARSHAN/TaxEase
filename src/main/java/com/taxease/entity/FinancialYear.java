package com.taxease.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Financial Year & Assessment Year entity for tax rule governing cycles.
 */
@Entity
@Table(name = "financial_years", uniqueConstraints = {
        @UniqueConstraint(name = "uk_financial_years_code", columnNames = {"year_code"})
}, indexes = {
        @Index(name = "idx_financial_years_code", columnList = "year_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialYear extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "year_code", length = 10, nullable = false, unique = true)
    private String yearCode; // e.g. "2024-25"

    @Column(name = "assessment_year", length = 10, nullable = false)
    private String assessmentYear; // e.g. "2025-26"

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "is_current", nullable = false)
    @Builder.Default
    private boolean isCurrent = false;

    @Column(name = "is_filing_active", nullable = false)
    @Builder.Default
    private boolean isFilingActive = true;
}

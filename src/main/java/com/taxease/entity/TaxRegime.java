package com.taxease.entity;

import com.taxease.entity.enums.RegimeType;
import jakarta.persistence.*;
import lombok.*;

/**
 * Entity representing an Income Tax Regime (Old Regime vs New Regime Sec 115BAC).
 */
@Entity
@Table(name = "tax_regimes", uniqueConstraints = {
        @UniqueConstraint(name = "uk_tax_regimes_code", columnNames = {"regime_code"})
}, indexes = {
        @Index(name = "idx_tax_regimes_code", columnList = "regime_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxRegime extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "regime_code", length = 30, nullable = false, unique = true)
    private RegimeType regimeCode;

    @Column(name = "name", length = 100, nullable = false)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private boolean isActive = true;
}

package com.taxease.entity;

import com.taxease.entity.enums.TaxComponentType;
import jakarta.persistence.*;
import lombok.*;

/**
 * Tax Component Definition Entity classifying computation components.
 */
@Entity
@Table(name = "tax_components", uniqueConstraints = {
        @UniqueConstraint(name = "uk_tax_components_code", columnNames = {"component_code"})
}, indexes = {
        @Index(name = "idx_tax_components_code", columnList = "component_code")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TaxComponent extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "component_code", length = 60, nullable = false, unique = true)
    private String componentCode; // e.g. GROSS_SALARY, HRA_EXEMPTION, STANDARD_DEDUCTION, REBATE_87A, CESS

    @Column(name = "component_name", length = 150, nullable = false)
    private String componentName;

    @Enumerated(EnumType.STRING)
    @Column(name = "component_type", length = 30, nullable = false)
    private TaxComponentType componentType;

    @Column(name = "description", length = 255)
    private String description;
}

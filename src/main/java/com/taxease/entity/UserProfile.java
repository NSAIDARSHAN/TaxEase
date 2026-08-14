package com.taxease.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.entity.enums.ResidentialStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

/**
 * Taxpayer Profile Entity storing demographics, PAN, and tax classification parameters.
 */
@Entity
@Table(name = "user_profiles", indexes = {
        @Index(name = "idx_user_profiles_pan", columnList = "pan_number")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserProfile extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true, foreignKey = @ForeignKey(name = "fk_user_profiles_user"))
    @JsonIgnore
    private User user;

    @Column(name = "pan_number", length = 10)
    private String panNumber;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Enumerated(EnumType.STRING)
    @Column(name = "residential_status", length = 35, nullable = false)
    @Builder.Default
    private ResidentialStatus residentialStatus = ResidentialStatus.RESIDENT_INDIVIDUAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "age_category", length = 20, nullable = false)
    @Builder.Default
    private AgeCategory ageCategory = AgeCategory.GENERAL;

    @Enumerated(EnumType.STRING)
    @Column(name = "employment_type", length = 30, nullable = false)
    @Builder.Default
    private EmploymentType employmentType = EmploymentType.SALARIED;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "is_metro_city", nullable = false)
    @Builder.Default
    private boolean isMetroCity = false;

    @Column(name = "address", length = 255)
    private String address;

    @Column(name = "pincode", length = 10)
    private String pincode;
}

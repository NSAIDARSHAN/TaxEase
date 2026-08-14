package com.taxease.dto.response;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.entity.enums.ResidentialStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Clean User Profile Response without sensitive security credentials.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileResponse {

    private Long userId;
    private String uuid;
    private String email;
    private String fullName;
    private String phoneNumber;
    private boolean isActive;
    private boolean isVerified;
    private List<String> roles;

    // Profile Details
    private String panNumber;
    private LocalDate dateOfBirth;
    private ResidentialStatus residentialStatus;
    private AgeCategory ageCategory;
    private EmploymentType employmentType;
    private String city;
    private boolean isMetroCity;
    private String address;
    private String pincode;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}

package com.taxease.dto.request;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.entity.enums.ResidentialStatus;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * User Profile Update Request Payload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProfileRequest {

    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    private String fullName;

    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be exactly 10 digits")
    private String phoneNumber;

    @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]{1}$", message = "PAN must follow valid Indian PAN format (e.g. ABCDE1234F)")
    private String panNumber;

    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    private ResidentialStatus residentialStatus;

    private AgeCategory ageCategory;

    private EmploymentType employmentType;

    private String city;

    private Boolean isMetroCity;

    private String address;

    @Pattern(regexp = "^[0-9]{6}$", message = "Pincode must be 6 digits")
    private String pincode;
}

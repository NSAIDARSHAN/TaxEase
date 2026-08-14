package com.taxease.dto.request;

import com.taxease.dto.enums.AgeCategory;
import com.taxease.dto.enums.EmploymentType;
import com.taxease.entity.enums.ResidentialStatus;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * User Registration Request Payload.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Invalid email format")
    @Size(max = 100, message = "Email must not exceed 100 characters")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 50, message = "Password must be between 8 and 50 characters")
    @Pattern(
            regexp = "^(?=.*[0-9])(?=.*[a-z])(?=.*[A-Z])(?=.*[@#$%^&+=!]).*$",
            message = "Password must contain at least one digit, one lowercase letter, one uppercase letter, and one special character"
    )
    private String password;

    @NotBlank(message = "Full name is required")
    @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
    private String fullName;

    @Pattern(regexp = "^[0-9]{10}$", message = "Phone number must be exactly 10 digits")
    private String phoneNumber;

    // Optional initial profile fields
    @Pattern(regexp = "^[A-Z]{5}[0-9]{4}[A-Z]{1}$", message = "PAN must follow valid Indian PAN format (e.g. ABCDE1234F)")
    private String panNumber;

    @Past(message = "Date of birth must be in the past")
    private LocalDate dateOfBirth;

    @Builder.Default
    private ResidentialStatus residentialStatus = ResidentialStatus.RESIDENT_INDIVIDUAL;

    @Builder.Default
    private AgeCategory ageCategory = AgeCategory.GENERAL;

    @Builder.Default
    private EmploymentType employmentType = EmploymentType.SALARIED;

    private String city;

    @Builder.Default
    private boolean isMetroCity = false;

    private String address;

    @Pattern(regexp = "^[0-9]{6}$", message = "Pincode must be 6 digits")
    private String pincode;
}

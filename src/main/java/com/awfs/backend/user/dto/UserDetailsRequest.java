package com.awfs.backend.user.dto;

import com.awfs.backend.user.domain.BloodGroup;
import com.awfs.backend.user.domain.Gender;
import com.awfs.backend.user.domain.NamePrefix;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Fields shared by create and update. Role and personCode are not editable. */
public record UserDetailsRequest(
        @NotNull NamePrefix namePrefix,
        @NotBlank @Size(max = 100) String name,
        @NotNull Gender gender,
        @NotNull BloodGroup bloodGroup,
        @NotNull @Past LocalDate dateOfBirth,
        @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "must be 10 digits") String mobile,
        @Email @Size(max = 120) String email,
        @Size(max = 20) String doorNo,
        @NotBlank @Size(max = 150) String addressLine1,
        @Size(max = 150) String addressLine2,
        @Size(max = 100) String landmark,
        @NotBlank @Size(max = 60) String city,
        @NotBlank @Size(max = 60) String state,
        @NotBlank @Pattern(regexp = "^[0-9]{6}$", message = "must be 6 digits") String pincode,
        @NotBlank @Size(max = 100) String emergencyContactName,
        @NotBlank @Pattern(regexp = "^[0-9]{10}$", message = "must be 10 digits") String emergencyContactMobile,
        LocalDate joiningDate,
        // MEMBER only
        @Size(max = 100) String occupation,
        @Size(max = 150) String organization,
        String sourceOfDiscovery,
        @Size(max = 10) String referredByPersonCode,
        @Size(max = 100) String referredByName,
        // TRAINER only
        @Size(max = 100) String specialization
) {
}

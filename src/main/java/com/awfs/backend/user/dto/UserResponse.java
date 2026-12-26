package com.awfs.backend.user.dto;

import com.awfs.backend.user.domain.BloodGroup;
import com.awfs.backend.user.domain.Gender;
import com.awfs.backend.user.domain.NamePrefix;
import com.awfs.backend.user.domain.Role;
import com.awfs.backend.user.domain.User;
import com.awfs.backend.user.domain.UserStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.UUID;

public record UserResponse(
        Role role,
        String personCode,
        String displayCode,
        NamePrefix namePrefix,
        String name,
        Gender gender,
        BloodGroup bloodGroup,
        LocalDate dateOfBirth,
        Integer age,
        String mobile,
        String email,
        String doorNo,
        String addressLine1,
        String addressLine2,
        String landmark,
        String city,
        String state,
        String pincode,
        String emergencyContactName,
        String emergencyContactMobile,
        LocalDate joiningDate,
        UserStatus status,
        String occupation,
        String organization,
        String sourceOfDiscovery,
        String referredByPersonCode,
        String referredByName,
        String specialization,
        boolean hasPhoto,
        UUID currentPhotoId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public static UserResponse from(User u, UUID currentPhotoId, LocalDate today) {
        Integer age = u.getDateOfBirth() == null ? null : Period.between(u.getDateOfBirth(), today).getYears();
        return new UserResponse(
                u.getRole(), u.getPersonCode(), u.getRole().display(u.getPersonCode()),
                u.getNamePrefix(), u.getName(), u.getGender(), u.getBloodGroup(),
                u.getDateOfBirth(), age, u.getMobile(), u.getEmail(),
                u.getDoorNo(), u.getAddressLine1(), u.getAddressLine2(), u.getLandmark(),
                u.getCity(), u.getState(), u.getPincode(),
                u.getEmergencyContactName(), u.getEmergencyContactMobile(),
                u.getJoiningDate(), u.getStatus(),
                u.getOccupation(), u.getOrganization(), u.getSourceOfDiscovery(),
                u.getReferredBy() == null ? null : u.getReferredBy().getPersonCode(),
                u.getReferredByName(), u.getSpecialization(), currentPhotoId != null, currentPhotoId,
                u.getCreatedAt(), u.getUpdatedAt());
    }
}

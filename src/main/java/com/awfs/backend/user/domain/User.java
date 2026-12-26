package com.awfs.backend.user.domain;

import com.awfs.backend.common.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import lombok.Setter;

import java.time.LocalDate;

/** Member, Staff or Trainer. One role per person; role and personCode never change. */
@Getter
@Setter
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private Role role;

    @Column(name = "person_code", nullable = false, length = 6, unique = true, updatable = false)
    private String personCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "name_prefix", nullable = false, length = 5)
    private NamePrefix namePrefix;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Gender gender;

    @Column(name = "blood_group", nullable = false, length = 3)
    private BloodGroup bloodGroup;

    @Column(name = "date_of_birth", nullable = false)
    private LocalDate dateOfBirth;

    @Column(nullable = false, length = 10)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String mobile;

    @Column(length = 120)
    private String email;

    @Column(name = "door_no", length = 20)
    private String doorNo;

    @Column(name = "address_line1", nullable = false, length = 150)
    private String addressLine1;

    @Column(name = "address_line2", length = 150)
    private String addressLine2;

    @Column(length = 100)
    private String landmark;

    @Column(nullable = false, length = 60)
    private String city;

    @Column(nullable = false, length = 60)
    private String state;

    @Column(nullable = false, length = 6)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String pincode;

    @Column(name = "emergency_contact_name", nullable = false, length = 100)
    private String emergencyContactName;

    @Column(name = "emergency_contact_mobile", nullable = false, length = 10)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String emergencyContactMobile;

    @Column(name = "joining_date", nullable = false)
    private LocalDate joiningDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private UserStatus status = UserStatus.ACTIVE;

    // MEMBER only
    @Column(length = 100)
    private String occupation;

    @Column(length = 150)
    private String organization;

    @Column(name = "source_of_discovery", columnDefinition = "text")
    private String sourceOfDiscovery;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "referred_by_user_id")
    private User referredBy;

    @Column(name = "referred_by_name", length = 100)
    private String referredByName;

    // TRAINER only
    @Column(length = 100)
    private String specialization;
}

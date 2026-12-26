package com.awfs.backend.user.domain;

import com.awfs.backend.common.entity.BaseEntity;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

/** Passport photo stored in DB. History kept; one is_current per person_code. */
@Getter
@Setter
@Entity
@Table(name = "user_photo")
public class UserPhoto extends BaseEntity {

    @Column(name = "person_code", nullable = false, length = 6, updatable = false)
    private String personCode;

    @Basic(fetch = FetchType.LAZY)
    @Column(name = "image_data", nullable = false, columnDefinition = "bytea")
    private byte[] imageData;

    @Column(name = "content_type", nullable = false, length = 30)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Integer sizeBytes;

    @Column(name = "is_current", nullable = false)
    private boolean current;
}

package com.awfs.backend.user.dto;

import com.awfs.backend.user.domain.UserPhoto;

import java.time.LocalDateTime;
import java.util.UUID;

public record PhotoInfoResponse(
        UUID photoId,
        String personCode,
        String contentType,
        Integer sizeBytes,
        boolean current,
        LocalDateTime createdAt
) {
    public static PhotoInfoResponse from(UserPhoto p) {
        return new PhotoInfoResponse(p.getId(), p.getPersonCode(), p.getContentType(),
                p.getSizeBytes(), p.isCurrent(), p.getCreatedAt());
    }
}

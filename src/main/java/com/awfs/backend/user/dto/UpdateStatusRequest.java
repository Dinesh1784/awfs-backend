package com.awfs.backend.user.dto;

import com.awfs.backend.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateStatusRequest(@NotNull UserStatus status) {
}

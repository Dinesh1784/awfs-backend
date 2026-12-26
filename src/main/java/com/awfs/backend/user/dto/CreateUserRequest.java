package com.awfs.backend.user.dto;

import com.awfs.backend.user.domain.Role;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

public record CreateUserRequest(
        @NotNull Role role,
        @NotNull @Valid UserDetailsRequest details
) {
}

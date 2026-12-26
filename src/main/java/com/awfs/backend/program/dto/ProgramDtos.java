package com.awfs.backend.program.dto;

import com.awfs.backend.program.domain.DurationType;
import com.awfs.backend.program.domain.MembershipPlan;
import com.awfs.backend.program.domain.Program;
import com.awfs.backend.program.domain.ProgramColor;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class ProgramDtos {

    private ProgramDtos() {
    }

    public record ProgramRequest(
            @NotBlank @Size(max = 60) String name,
            String description,
            Boolean requiresTrainer) {
    }

    public record PlanRequest(
            @NotNull DurationType durationType,
            @NotNull @DecimalMin("0.00") @DecimalMax("99999999.99") @Digits(integer = 8, fraction = 2) BigDecimal price,
            String description) {
    }

    public record PlanUpdateRequest(
            @NotNull @DecimalMin("0.00") @DecimalMax("99999999.99") @Digits(integer = 8, fraction = 2) BigDecimal price,
            String description) {
    }

    public record ActiveRequest(@NotNull Boolean active) {
    }

    public record PlanResponse(UUID id, DurationType durationType, int durationMonths, BigDecimal price,
                               String description, boolean active) {
        public static PlanResponse from(MembershipPlan p) {
            return new PlanResponse(p.getId(), p.getDurationType(), p.getDurationMonths(), p.getPrice(),
                    p.getDescription(), p.isActive());
        }
    }

    public record ProgramResponse(UUID id, String name, String description, ProgramColor color,
                                  boolean isDefault, boolean requiresTrainer, boolean active,
                                  List<PlanResponse> plans) {
        public static ProgramResponse from(Program p) {
            return new ProgramResponse(p.getId(), p.getName(), p.getDescription(), p.getColor(),
                    p.isDefaultProgram(), p.isRequiresTrainer(), p.isActive(),
                    p.getPlans().stream().map(PlanResponse::from).toList());
        }
    }
}

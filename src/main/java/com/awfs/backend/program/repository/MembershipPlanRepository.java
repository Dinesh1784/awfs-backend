package com.awfs.backend.program.repository;

import com.awfs.backend.program.domain.DurationType;
import com.awfs.backend.program.domain.MembershipPlan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface MembershipPlanRepository extends JpaRepository<MembershipPlan, UUID> {

    boolean existsByProgramIdAndDurationTypeAndActiveTrue(UUID programId, DurationType durationType);

    boolean existsByProgramIdAndDurationTypeAndActiveTrueAndIdNot(UUID programId, DurationType durationType, UUID id);
}

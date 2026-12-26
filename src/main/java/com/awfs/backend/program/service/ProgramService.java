package com.awfs.backend.program.service;

import com.awfs.backend.common.exception.BadRequestException;
import com.awfs.backend.common.exception.ConflictException;
import com.awfs.backend.common.exception.NotFoundException;
import com.awfs.backend.program.domain.MembershipPlan;
import com.awfs.backend.program.domain.Program;
import com.awfs.backend.program.domain.ProgramColor;
import com.awfs.backend.program.dto.ProgramDtos.PlanRequest;
import com.awfs.backend.program.dto.ProgramDtos.PlanResponse;
import com.awfs.backend.program.dto.ProgramDtos.PlanUpdateRequest;
import com.awfs.backend.program.dto.ProgramDtos.ProgramRequest;
import com.awfs.backend.program.dto.ProgramDtos.ProgramResponse;
import com.awfs.backend.program.repository.MembershipPlanRepository;
import com.awfs.backend.program.repository.ProgramRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ProgramService {

    private final ProgramRepository programRepository;
    private final MembershipPlanRepository planRepository;

    @Transactional(readOnly = true)
    public List<ProgramResponse> list(Boolean active) {
        return programRepository.findAllWithPlans(active).stream().map(ProgramResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public ProgramResponse get(UUID id) {
        return ProgramResponse.from(getProgram(id));
    }

    @Transactional
    public ProgramResponse create(ProgramRequest req) {
        String name = req.name().trim();
        if (programRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Program already exists: " + name);
        }
        Program p = new Program();
        p.setName(name);
        p.setDescription(blankToNull(req.description()));
        p.setRequiresTrainer(Boolean.TRUE.equals(req.requiresTrainer()));
        p.setColor(ProgramColor.random());
        p.setActive(true);
        return ProgramResponse.from(programRepository.save(p));
    }

    @Transactional
    public ProgramResponse update(UUID id, ProgramRequest req) {
        Program p = getProgram(id);
        String name = req.name().trim();
        if (programRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Program already exists: " + name);
        }
        p.setName(name);
        p.setDescription(blankToNull(req.description()));
        p.setRequiresTrainer(Boolean.TRUE.equals(req.requiresTrainer()));
        return ProgramResponse.from(p);
    }

    @Transactional
    public ProgramResponse setActive(UUID id, boolean active) {
        Program p = getProgram(id);
        if (!active && p.isDefaultProgram()) {
            throw new BadRequestException("The default program cannot be deactivated. Make another program default first.");
        }
        p.setActive(active);
        return ProgramResponse.from(p);
    }

    @Transactional
    public ProgramResponse makeDefault(UUID id) {
        Program p = getProgram(id);
        if (!p.isActive()) {
            throw new BadRequestException("Activate the program before making it the default");
        }
        if (!p.isDefaultProgram()) {
            programRepository.clearDefault();
            p = getProgram(id);
            p.setDefaultProgram(true);
        }
        return ProgramResponse.from(p);
    }

    @Transactional
    public PlanResponse addPlan(UUID programId, PlanRequest req) {
        Program p = getProgram(programId);
        if (planRepository.existsByProgramIdAndDurationTypeAndActiveTrue(programId, req.durationType())) {
            throw new ConflictException(p.getName() + " already has an active " + req.durationType() + " plan");
        }
        MembershipPlan plan = new MembershipPlan();
        plan.setProgram(p);
        plan.setDurationType(req.durationType());
        plan.setDurationMonths((short) req.durationType().getMonths());
        plan.setPrice(req.price());
        plan.setDescription(blankToNull(req.description()));
        plan.setActive(true);
        return PlanResponse.from(planRepository.save(plan));
    }

    @Transactional
    public PlanResponse updatePlan(UUID planId, PlanUpdateRequest req) {
        MembershipPlan plan = getPlan(planId);
        plan.setPrice(req.price());
        plan.setDescription(blankToNull(req.description()));
        return PlanResponse.from(plan);
    }

    @Transactional
    public PlanResponse setPlanActive(UUID planId, boolean active) {
        MembershipPlan plan = getPlan(planId);
        if (active && planRepository.existsByProgramIdAndDurationTypeAndActiveTrueAndIdNot(
                plan.getProgram().getId(), plan.getDurationType(), planId)) {
            throw new ConflictException("Another active " + plan.getDurationType() + " plan exists for this program");
        }
        plan.setActive(active);
        return PlanResponse.from(plan);
    }

    private Program getProgram(UUID id) {
        return programRepository.findById(id).orElseThrow(() -> new NotFoundException("Program not found: " + id));
    }

    private MembershipPlan getPlan(UUID id) {
        return planRepository.findById(id).orElseThrow(() -> new NotFoundException("Plan not found: " + id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}

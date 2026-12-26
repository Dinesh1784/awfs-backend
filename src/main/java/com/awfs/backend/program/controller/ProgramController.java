package com.awfs.backend.program.controller;

import com.awfs.backend.program.dto.ProgramDtos.ActiveRequest;
import com.awfs.backend.program.dto.ProgramDtos.PlanRequest;
import com.awfs.backend.program.dto.ProgramDtos.PlanResponse;
import com.awfs.backend.program.dto.ProgramDtos.PlanUpdateRequest;
import com.awfs.backend.program.dto.ProgramDtos.ProgramRequest;
import com.awfs.backend.program.dto.ProgramDtos.ProgramResponse;
import com.awfs.backend.program.service.ProgramService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProgramController {

    private final ProgramService service;

    @GetMapping("/programs")
    public List<ProgramResponse> list(@RequestParam(required = false) Boolean active) {
        return service.list(active);
    }

    @GetMapping("/programs/{id}")
    public ProgramResponse get(@PathVariable UUID id) {
        return service.get(id);
    }

    @PostMapping("/programs")
    @ResponseStatus(HttpStatus.CREATED)
    public ProgramResponse create(@Valid @RequestBody ProgramRequest req) {
        return service.create(req);
    }

    @PutMapping("/programs/{id}")
    public ProgramResponse update(@PathVariable UUID id, @Valid @RequestBody ProgramRequest req) {
        return service.update(id, req);
    }

    @PatchMapping("/programs/{id}/status")
    public ProgramResponse setActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest req) {
        return service.setActive(id, req.active());
    }

    @PatchMapping("/programs/{id}/default")
    public ProgramResponse makeDefault(@PathVariable UUID id) {
        return service.makeDefault(id);
    }

    @PostMapping("/programs/{id}/plans")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResponse addPlan(@PathVariable UUID id, @Valid @RequestBody PlanRequest req) {
        return service.addPlan(id, req);
    }

    @PutMapping("/plans/{id}")
    public PlanResponse updatePlan(@PathVariable UUID id, @Valid @RequestBody PlanUpdateRequest req) {
        return service.updatePlan(id, req);
    }

    @PatchMapping("/plans/{id}/status")
    public PlanResponse setPlanActive(@PathVariable UUID id, @Valid @RequestBody ActiveRequest req) {
        return service.setPlanActive(id, req.active());
    }
}

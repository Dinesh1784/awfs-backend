package com.awfs.backend.dashboard;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService service;

    @GetMapping
    public DashboardService.DashboardResponse get(@RequestParam(required = false) Integer year) {
        return service.get(year);
    }

    @GetMapping("/expiring")
    public DashboardService.PagedResponse<DashboardService.ExpiringRow> expiring(
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return service.expiring(q, page, size);
    }

    @GetMapping("/lapsed")
    public DashboardService.PagedResponse<DashboardService.LapsedRow> lapsed(
            @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "15") int size) {
        return service.lapsed(q, page, size);
    }
}

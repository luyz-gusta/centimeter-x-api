package com.fiap.centimeterx.controllers;

import com.fiap.centimeterx.domain.dto.dashboard.DashboardResponseDTO;
import com.fiap.centimeterx.infra.security.SecurityUtils;
import com.fiap.centimeterx.service.DashboardService;
import com.fiap.centimeterx.specs.DashboardControllerSpecs;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController implements DashboardControllerSpecs {

    private final DashboardService dashboardService;

    @Override
    @GetMapping
    public DashboardResponseDTO dashboard() {
        return dashboardService.get(SecurityUtils.requireCurrentUser());
    }
}

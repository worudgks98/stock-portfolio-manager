package com.portfolio.stockmanager.domain.chart.controller;

import com.portfolio.stockmanager.global.config.LoginSession;
import com.portfolio.stockmanager.domain.chart.dto.AllocationResponse;
import com.portfolio.stockmanager.domain.chart.service.ChartService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class ChartApiController {

    private final ChartService chartService;

    @GetMapping("/api/chart/allocation")
    public List<AllocationResponse> allocation(HttpServletRequest httpRequest){
        return chartService.getAllocation(LoginSession.requireMemberId(httpRequest));
    }
}

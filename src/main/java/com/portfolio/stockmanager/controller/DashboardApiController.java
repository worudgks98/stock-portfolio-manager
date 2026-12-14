package com.portfolio.stockmanager.controller;

import com.portfolio.stockmanager.config.LoginSession;
import com.portfolio.stockmanager.dto.DashboardResponse;
import com.portfolio.stockmanager.dto.SnapshotResponse;
import com.portfolio.stockmanager.service.DashboardService;
import com.portfolio.stockmanager.service.SnapshotService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class DashboardApiController {

    private final DashboardService dashboardService;
    private final SnapshotService snapshotService;

    @GetMapping("/api/dashboard")
    public DashboardResponse dashboard(HttpServletRequest httpRequest){
        return dashboardService.getDashboard(LoginSession.requireMemberId(httpRequest));
    }

    /** 일별 포트폴리오 추이. days=0이면 전체 기간 */
    @GetMapping("/api/dashboard/history")
    public List<SnapshotResponse> history(HttpServletRequest httpRequest,
                                          @RequestParam(defaultValue = "30") int days) {
        return snapshotService.history(LoginSession.requireMemberId(httpRequest), days);
    }
}

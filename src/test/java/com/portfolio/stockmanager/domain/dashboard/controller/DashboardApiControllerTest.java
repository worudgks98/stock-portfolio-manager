package com.portfolio.stockmanager.domain.dashboard.controller;

import com.portfolio.stockmanager.domain.dashboard.dto.DashboardResponse;
import com.portfolio.stockmanager.domain.dashboard.service.DashboardService;
import com.portfolio.stockmanager.domain.snapshot.dto.SnapshotResponse;
import com.portfolio.stockmanager.domain.snapshot.service.SnapshotService;
import com.portfolio.stockmanager.global.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(DashboardApiController.class)
@Import(SecurityConfig.class)
class DashboardApiControllerTest {

    private static final String LOGIN = "LOGIN_MEMBER_ID";

    @Autowired MockMvc mockMvc;
    @MockitoBean DashboardService dashboardService;
    @MockitoBean SnapshotService snapshotService;

    @Test
    void 대시보드_합계를_조회한다() throws Exception {
        when(dashboardService.getDashboard(1L)).thenReturn(new DashboardResponse(1000L, 1500L, 500L, 50.0, 70L));

        mockMvc.perform(get("/api/dashboard").sessionAttr(LOGIN, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profit").value(500))
                .andExpect(jsonPath("$.realizedProfit").value(70));
    }

    @Test
    void 추이는_기본_30일이고_기간을_지정할_수_있다() throws Exception {
        when(snapshotService.history(1L, 30)).thenReturn(List.of(
                new SnapshotResponse(LocalDate.of(2025, 3, 4), 1000, 1500, 500, 50.0)));

        mockMvc.perform(get("/api/dashboard/history").sessionAttr(LOGIN, 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].date").value("2025-03-04"));
        mockMvc.perform(get("/api/dashboard/history").param("days", "7").sessionAttr(LOGIN, 1L))
                .andExpect(status().isOk());

        verify(snapshotService).history(1L, 7);
    }

    @Test
    void 기간이_숫자가_아니면_400을_반환한다() throws Exception {
        mockMvc.perform(get("/api/dashboard/history").param("days", "abc").sessionAttr(LOGIN, 1L))
                .andExpect(status().isBadRequest());
    }

    @Test
    void 로그인하지_않으면_조회할_수_없다() throws Exception {
        mockMvc.perform(get("/api/dashboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/dashboard/history")).andExpect(status().isUnauthorized());
    }
}

package com.portfolio.stockmanager.domain.chart.controller;

import com.portfolio.stockmanager.domain.chart.dto.AllocationResponse;
import com.portfolio.stockmanager.domain.chart.service.ChartService;
import com.portfolio.stockmanager.global.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ChartApiController.class)
@Import(SecurityConfig.class)
class ChartApiControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean ChartService chartService;

    @Test
    void 종목별_비중을_조회한다() throws Exception {
        when(chartService.getAllocation(1L)).thenReturn(List.of(new AllocationResponse("삼성전자", 3000L)));

        mockMvc.perform(get("/api/chart/allocation").sessionAttr("LOGIN_MEMBER_ID", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].stockName").value("삼성전자"))
                .andExpect(jsonPath("$[0].investment").value(3000));
    }

    @Test
    void 로그인하지_않으면_조회할_수_없다() throws Exception {
        mockMvc.perform(get("/api/chart/allocation")).andExpect(status().isUnauthorized());
    }
}

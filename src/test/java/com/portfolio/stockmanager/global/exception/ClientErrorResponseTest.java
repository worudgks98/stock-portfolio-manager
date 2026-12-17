package com.portfolio.stockmanager.global.exception;

import com.portfolio.stockmanager.domain.snapshot.service.SnapshotService;
import com.portfolio.stockmanager.domain.stock.controller.StockApiController;
import com.portfolio.stockmanager.domain.stock.service.StockService;
import com.portfolio.stockmanager.global.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** 잘못된 요청이 서버 오류(500)가 아닌 4xx로 응답하는지 실제 라우팅으로 확인한다. */
@WebMvcTest(StockApiController.class)
@Import(SecurityConfig.class)
class ClientErrorResponseTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean StockService stockService;
    @MockitoBean SnapshotService snapshotService;

    @Test
    void 없는_주소는_404로_응답한다() throws Exception {
        mockMvc.perform(get("/api/nope"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("요청한 주소를 찾을 수 없습니다."));
    }

    @Test
    void 지원하지_않는_메서드는_405와_허용_메서드로_응답한다() throws Exception {
        mockMvc.perform(patch("/api/stocks"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(header().exists("Allow"))
                .andExpect(jsonPath("$.message").value("지원하지 않는 요청 방식입니다."));
    }

    @Test
    void 필수_파라미터가_없으면_400으로_응답한다() throws Exception {
        mockMvc.perform(get("/api/stocks/ticker"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다."));
    }

    @Test
    void JSON이_아닌_본문은_415로_응답한다() throws Exception {
        mockMvc.perform(post("/api/stocks").contentType(MediaType.TEXT_PLAIN).content("hello"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.message").value("지원하지 않는 데이터 형식입니다."));
    }
}

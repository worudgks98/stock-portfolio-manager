package com.portfolio.stockmanager.global.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private final MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new FailingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();

    @Test
    void ApiException은_지정한_상태와_메시지로_응답한다() throws Exception {
        mockMvc.perform(get("/api-exception"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("없습니다."));
    }

    @Test
    void 예상하지_못한_오류는_내부_정보를_숨기고_500으로_응답한다() throws Exception {
        mockMvc.perform(get("/unexpected"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("서버 오류가 발생했습니다."));
    }

    @Test
    void 잘못된_JSON과_경로_값은_400으로_응답한다() throws Exception {
        mockMvc.perform(post("/body").contentType(MediaType.APPLICATION_JSON).content("{broken"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("요청 형식이 올바르지 않습니다."));
        mockMvc.perform(get("/number/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("요청 값이 올바르지 않습니다."));
    }

    @RestController
    static class FailingController {

        @GetMapping("/api-exception")
        void apiException() {
            throw ApiException.notFound("없습니다.");
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("내부 정보");
        }

        @GetMapping("/number/{id}")
        Long number(@PathVariable("id") Long id) {
            return id;
        }

        @PostMapping("/body")
        void body(@RequestBody Map<String, String> body) {
        }
    }
}

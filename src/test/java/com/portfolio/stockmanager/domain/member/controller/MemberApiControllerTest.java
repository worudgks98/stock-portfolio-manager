package com.portfolio.stockmanager.domain.member.controller;

import com.portfolio.stockmanager.domain.member.dto.MemberResponse;
import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.member.service.MemberService;
import com.portfolio.stockmanager.global.config.SecurityConfig;
import com.portfolio.stockmanager.global.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(MemberApiController.class)
@Import(SecurityConfig.class)
class MemberApiControllerTest {

    @Autowired MockMvc mockMvc;
    @MockitoBean MemberService memberService;

    private final MemberResponse member = new MemberResponse(
            Member.builder().id(1L).email("a@example.com").password("encoded").name("홍길동").build());

    @Test
    void 회원가입하면_201과_회원_id를_반환한다() throws Exception {
        when(memberService.signup(any())).thenReturn(1L);

        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"a@example.com","password":"test1234","name":"홍길동"}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$").value(1));
    }

    @Test
    void 회원가입_입력값이_잘못되면_400과_안내를_반환한다() throws Exception {
        mockMvc.perform(post("/api/members").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-email","password":"test1234","name":"홍길동"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("이메일 형식이 올바르지 않습니다."));

        verifyNoInteractions(memberService);
    }

    @Test
    void 로그인하면_세션이_만들어져_내_정보를_조회할_수_있다() throws Exception {
        when(memberService.login(any())).thenReturn(member);
        when(memberService.findById(1L)).thenReturn(member);

        MockHttpSession session = (MockHttpSession) mockMvc.perform(post("/api/members/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"a@example.com","password":"test1234"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("홍길동"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/api/members/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void 로그인에_실패하면_세션을_만들지_않는다() throws Exception {
        when(memberService.login(any()))
                .thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."));

        var result = mockMvc.perform(post("/api/members/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"a@example.com","password":"wrong"}"""))
                .andExpect(status().isUnauthorized())
                .andReturn();

        assertThat(result.getRequest().getSession(false)).isNull();
    }

    @Test
    void 로그아웃하면_세션을_폐기한다() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/members/logout").session(session))
                .andExpect(status().isNoContent());

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void 로그인하지_않으면_내_정보를_조회할_수_없다() throws Exception {
        mockMvc.perform(get("/api/members/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("로그인이 필요합니다."));
    }
}

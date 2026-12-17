package com.portfolio.stockmanager.global.config;

import com.portfolio.stockmanager.global.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LoginSessionTest {

    private final MockHttpServletRequest request = new MockHttpServletRequest();

    @Test
    void 로그인하면_기존_세션을_버리고_새_세션에_저장한다() {
        MockHttpSession old = new MockHttpSession();
        request.setSession(old);

        LoginSession.login(request, 1L);

        assertThat(old.isInvalid()).isTrue();
        assertThat(request.getSession(false)).isNotSameAs(old);
        assertThat(LoginSession.requireMemberId(request)).isEqualTo(1L);
    }

    @Test
    void 로그아웃하면_로그인이_필요하다() {
        LoginSession.login(request, 1L);

        LoginSession.logout(request);

        assertThatThrownBy(() -> LoginSession.requireMemberId(request)).isInstanceOf(ApiException.class);
    }

    @Test
    void 세션이_없으면_새로_만들지_않고_거절한다() {
        assertThatThrownBy(() -> LoginSession.requireMemberId(request)).isInstanceOf(ApiException.class);
        assertThat(request.getSession(false)).isNull();
    }
}

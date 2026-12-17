package com.portfolio.stockmanager.domain.member.dto;

import org.junit.jupiter.api.Test;

import static com.portfolio.stockmanager.support.Validation.messages;
import static org.assertj.core.api.Assertions.assertThat;

class LoginRequestTest {

    @Test
    void 이메일과_비밀번호는_필수다() {
        assertThat(messages(new LoginRequest()))
                .containsExactlyInAnyOrder("이메일을 입력하세요.", "비밀번호를 입력하세요.");
    }
}

package com.portfolio.stockmanager.domain.member.dto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static com.portfolio.stockmanager.support.Validation.messages;
import static org.assertj.core.api.Assertions.assertThat;

class MemberSignupRequestTest {

    @Test
    void 올바른_입력은_통과한다() {
        assertThat(messages(request("a@example.com", "1234", "홍길동"))).isEmpty();
        assertThat(messages(request("a@example.com", "a".repeat(72), "홍길동"))).isEmpty();
    }

    @Test
    void 이메일_형식을_검사한다() {
        assertThat(messages(request("not-email", "1234", "홍길동")))
                .containsExactly("이메일 형식이 올바르지 않습니다.");
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 73})
    void 비밀번호는_4자에서_72자여야_한다(int length) {
        assertThat(messages(request("a@example.com", "a".repeat(length), "홍길동")))
                .containsExactly("비밀번호는 4~72자로 입력하세요.");
    }

    @Test
    void 빈_값은_거절한다() {
        assertThat(messages(request(null, null, " "))).containsExactlyInAnyOrder(
                "이메일을 입력하세요.", "비밀번호를 입력하세요.", "이름을 입력하세요.");
    }

    private static MemberSignupRequest request(String email, String password, String name) {
        MemberSignupRequest request = new MemberSignupRequest();
        request.setEmail(email);
        request.setPassword(password);
        request.setName(name);
        return request;
    }
}

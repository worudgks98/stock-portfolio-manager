package com.portfolio.stockmanager.domain.member.service;

import com.portfolio.stockmanager.domain.member.dto.LoginRequest;
import com.portfolio.stockmanager.domain.member.dto.MemberSignupRequest;
import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.domain.member.repository.MemberRepository;
import com.portfolio.stockmanager.global.exception.ApiException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MemberServiceTest {

    @Mock MemberRepository memberRepository;

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private MemberService memberService;

    @BeforeEach
    void setUp() {
        memberService = new MemberService(memberRepository, encoder);
    }

    @Test
    void 회원가입하면_비밀번호를_암호화하고_공백을_제거해_저장한다() {
        when(memberRepository.save(any())).thenReturn(Member.builder().id(1L).build());

        assertThat(memberService.signup(signup(" a@example.com ", "test1234", " 홍길동 "))).isEqualTo(1L);

        ArgumentCaptor<Member> saved = ArgumentCaptor.forClass(Member.class);
        verify(memberRepository).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("a@example.com");
        assertThat(saved.getValue().getName()).isEqualTo("홍길동");
        assertThat(saved.getValue().getPassword()).isNotEqualTo("test1234");
        assertThat(encoder.matches("test1234", saved.getValue().getPassword())).isTrue();
    }

    @Test
    void 이미_있는_이메일이면_가입할_수_없다() {
        when(memberRepository.existsByEmail("a@example.com")).thenReturn(true);

        ApiException e = catchThrowableOfType(ApiException.class,
                () -> memberService.signup(signup("a@example.com", "test1234", "홍길동")));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        verify(memberRepository, never()).save(any());
    }

    @Test
    void 비밀번호가_맞으면_로그인한다() {
        when(memberRepository.findByEmail("a@example.com")).thenReturn(Optional.of(savedMember()));

        assertThat(memberService.login(login("a@example.com", "test1234")).getId()).isEqualTo(1L);
    }

    @Test
    void 이메일이_없거나_비밀번호가_틀리면_같은_오류를_준다() {
        when(memberRepository.findByEmail("a@example.com")).thenReturn(Optional.of(savedMember()));
        when(memberRepository.findByEmail("none@example.com")).thenReturn(Optional.empty());

        ApiException wrongPassword = catchThrowableOfType(ApiException.class,
                () -> memberService.login(login("a@example.com", "wrong")));
        ApiException noMember = catchThrowableOfType(ApiException.class,
                () -> memberService.login(login("none@example.com", "test1234")));

        // 가입 여부를 추측할 수 없도록 메시지가 같아야 한다
        assertThat(wrongPassword.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(noMember.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(wrongPassword.getMessage()).isEqualTo(noMember.getMessage());
    }

    @Test
    void 없는_회원을_조회하면_로그인이_필요하다고_응답한다() {
        when(memberRepository.findById(9L)).thenReturn(Optional.empty());

        ApiException e = catchThrowableOfType(ApiException.class, () -> memberService.findById(9L));

        assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    private Member savedMember() {
        return Member.builder().id(1L).email("a@example.com").name("홍길동")
                .password(encoder.encode("test1234")).build();
    }

    private static MemberSignupRequest signup(String email, String password, String name) {
        MemberSignupRequest request = new MemberSignupRequest();
        request.setEmail(email);
        request.setPassword(password);
        request.setName(name);
        return request;
    }

    private static LoginRequest login(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}

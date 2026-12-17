package com.portfolio.stockmanager.domain.member.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static com.portfolio.stockmanager.support.Fixtures.member;
import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class MemberRepositoryTest {

    @Autowired MemberRepository memberRepository;

    @Test
    void 이메일로_회원을_찾는다() {
        Long id = memberRepository.save(member("a@example.com")).getId();

        assertThat(memberRepository.findByEmail("a@example.com")).get().extracting("id").isEqualTo(id);
        assertThat(memberRepository.findByEmail("b@example.com")).isEmpty();
        assertThat(memberRepository.existsByEmail("a@example.com")).isTrue();
        assertThat(memberRepository.existsByEmail("b@example.com")).isFalse();
    }

    @Test
    void 잠금_조회로도_회원을_찾는다() {
        Long id = memberRepository.save(member("a@example.com")).getId();

        assertThat(memberRepository.findByIdForUpdate(id)).isPresent();
        assertThat(memberRepository.findByIdForUpdate(id + 1)).isEmpty();
    }
}

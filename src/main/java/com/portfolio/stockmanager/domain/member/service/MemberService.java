package com.portfolio.stockmanager.domain.member.service;

import com.portfolio.stockmanager.domain.member.dto.LoginRequest;
import com.portfolio.stockmanager.domain.member.dto.MemberResponse;
import com.portfolio.stockmanager.domain.member.dto.MemberSignupRequest;
import com.portfolio.stockmanager.domain.member.entity.Member;
import com.portfolio.stockmanager.global.exception.ApiException;
import com.portfolio.stockmanager.domain.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class MemberService {

    private final MemberRepository memberRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    @Transactional
    public Long signup(MemberSignupRequest request) {

        String email = request.getEmail().trim();

        if (memberRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "이미 존재하는 이메일입니다.");
        }

        Member member = Member.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .name(request.getName().trim())
                .build();

        return memberRepository.save(member).getId();
    }

    @Transactional(readOnly = true)
    public MemberResponse login(LoginRequest request){

        Member member = memberRepository
                .findByEmail(request.getEmail().trim())
                .filter(m -> passwordEncoder.matches(request.getPassword(), m.getPassword()))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.UNAUTHORIZED,
                        "이메일 또는 비밀번호가 올바르지 않습니다."
                ));

        return new MemberResponse(member);
    }

    @Transactional(readOnly = true)
    public MemberResponse findById(Long memberId) {

        return memberRepository.findById(memberId)
                .map(MemberResponse::new)
                .orElseThrow(ApiException::unauthorized);
    }
}

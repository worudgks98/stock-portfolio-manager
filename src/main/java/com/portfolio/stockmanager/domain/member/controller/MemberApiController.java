package com.portfolio.stockmanager.domain.member.controller;

import com.portfolio.stockmanager.global.config.LoginSession;
import com.portfolio.stockmanager.domain.member.dto.LoginRequest;
import com.portfolio.stockmanager.domain.member.dto.MemberResponse;
import com.portfolio.stockmanager.domain.member.dto.MemberSignupRequest;
import com.portfolio.stockmanager.domain.member.service.MemberService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/members")
public class MemberApiController {

    private final MemberService memberService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Long signup(@Valid @RequestBody MemberSignupRequest request) {
        return memberService.signup(request);
    }

    @PostMapping("/login")
    public MemberResponse login(HttpServletRequest httpRequest,
                                @Valid @RequestBody LoginRequest request) {

        MemberResponse member = memberService.login(request);
        LoginSession.login(httpRequest, member.getId());
        return member;
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(HttpServletRequest httpRequest) {
        LoginSession.logout(httpRequest);
    }

    @GetMapping("/me")
    public MemberResponse me(HttpServletRequest httpRequest) {
        return memberService.findById(LoginSession.requireMemberId(httpRequest));
    }
}

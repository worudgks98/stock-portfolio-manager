package com.portfolio.stockmanager.global.config;

import com.portfolio.stockmanager.global.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * 로그인한 회원 id를 HTTP 세션에 저장/조회한다.
 * 클라이언트가 보낸 memberId를 믿지 않고, 서버 세션 기준으로만 본인을 식별한다.
 */
public final class LoginSession {

    private static final String MEMBER_ID = "LOGIN_MEMBER_ID";

    private LoginSession() {
    }

    public static void login(HttpServletRequest request, Long memberId) {
        // 세션 고정 공격 방지: 기존 세션을 버리고 새로 발급
        HttpSession old = request.getSession(false);
        if (old != null) {
            old.invalidate();
        }
        request.getSession(true).setAttribute(MEMBER_ID, memberId);
    }

    public static void logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }

    public static Long requireMemberId(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        Object memberId = session == null ? null : session.getAttribute(MEMBER_ID);
        if (memberId == null) {
            throw ApiException.unauthorized();
        }
        return (Long) memberId;
    }
}

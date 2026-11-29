package com.jjj.jjj.domain.auth.util;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
// Refresh Token을 전달하거나 삭제하기 위한 쿠키를 생성하는 클래스
public class RefreshTokenCookieProvider {

    public static final String REFRESH_TOKEN_COOKIE = "refreshToken";

    private final Duration refreshTokenExpiration;

    public RefreshTokenCookieProvider(@Value("${jwt.refresh-expiration}") Duration refreshTokenExpiration) {
        this.refreshTokenExpiration = refreshTokenExpiration;
    }

    // Refresh Token을 담아 클라이언트에 전달할 쿠키를 생성
    public ResponseCookie create(String refreshToken) {
        // Refresh Token 쿠키의 공통 속성을 설정
        return base(refreshToken)
                .maxAge(refreshTokenExpiration)
                .build();
    }

    // 클라이언트의 Refresh Token 쿠키를 삭제하도록 만료 쿠키를 생성
    public ResponseCookie delete() {
        // Refresh Token 쿠키의 공통 속성을 설정
        return base("")
                .maxAge(0)
                .build();
    }

    // Refresh Token 쿠키의 공통 속성을 설정
    private ResponseCookie.ResponseCookieBuilder base(String value) {
        return ResponseCookie.from(REFRESH_TOKEN_COOKIE, value)
                .httpOnly(true)
                .secure(true)
                .sameSite("Strict")
                .path("/");
    }
}

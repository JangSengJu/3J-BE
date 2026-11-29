package com.jjj.jjj.domain.auth.controller;

import com.jjj.jjj.domain.auth.dto.request.SignInRequest;
import com.jjj.jjj.domain.auth.dto.request.SignUpRequest;
import com.jjj.jjj.domain.auth.dto.response.AccessTokenResponse;
import com.jjj.jjj.domain.auth.dto.response.MeResponse;
import com.jjj.jjj.domain.auth.dto.response.SignInResponse;
import com.jjj.jjj.domain.auth.dto.response.SignUpResponse;
import com.jjj.jjj.domain.auth.service.AuthService;
import com.jjj.jjj.domain.auth.util.RefreshTokenCookieProvider;
import com.jjj.jjj.global.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
// 회원가입, 로그인, 토큰 갱신 및 사용자 정보 조회 요청을 처리하는 컨트롤러
public class AuthController {

    private final AuthService authService;
    private final RefreshTokenCookieProvider refreshTokenCookieProvider;

    @PostMapping("/signup")
    // 회원가입 요청을 검증하고 신규 회원을 등록
    public ResponseEntity<ApiResponse<SignUpResponse>> signUp(@Valid @RequestBody SignUpRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(authService.signUp(request)));
    }

    @PostMapping("/signin")
    // 로그인 정보를 확인하고 인증 결과와 Refresh Token을 생성
    public ResponseEntity<ApiResponse<SignInResponse>> signIn(@Valid @RequestBody SignInRequest request) {
        AuthService.SignInResult result = authService.signIn(request);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookieProvider.create(result.refreshToken()).toString())
                .body(ApiResponse.ok(result.response()));
    }

    @PostMapping("/refresh")
    // Refresh Token을 검증하고 토큰을 갱신
    public ResponseEntity<ApiResponse<AccessTokenResponse>> refresh(
            @CookieValue(value = RefreshTokenCookieProvider.REFRESH_TOKEN_COOKIE, required = false) String refreshToken
    ) {
        AuthService.RefreshResult result = authService.refresh(refreshToken);

        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookieProvider.create(result.refreshToken()).toString())
                .body(ApiResponse.ok(new AccessTokenResponse(result.accessToken())));
    }

    @PostMapping("/signout")
    // Refresh Token을 폐기해 로그아웃 처리
    public ResponseEntity<Void> signOut(
            @CookieValue(value = RefreshTokenCookieProvider.REFRESH_TOKEN_COOKIE, required = false) String refreshToken
    ) {
        authService.signOut(refreshToken);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookieProvider.delete().toString())
                .build();
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<MeResponse>> me(Authentication authentication) {
        Long memberId = Long.valueOf(authentication.getName());

        return ResponseEntity.ok(ApiResponse.ok(authService.getMe(memberId)));
    }
}

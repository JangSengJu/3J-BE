package com.jjj.jjj.domain.auth.dto.response;

// 로그인 성공 시 반환하는 사용자 및 토큰 정보를 표현하는 DTO
public record SignInResponse(
        String accessToken,
        UserResponse user
) {
}

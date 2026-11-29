package com.jjj.jjj.domain.auth.dto.response;

// 현재 로그인한 사용자 정보 응답 데이터를 표현하는 DTO
public record MeResponse(
        UserResponse user
) {
}

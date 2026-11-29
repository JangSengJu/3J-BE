package com.jjj.jjj.domain.auth.dto.response;

// 회원가입 성공 시 반환하는 사용자 정보를 표현하는 DTO
public record SignUpResponse(
        UserResponse user
) {
}

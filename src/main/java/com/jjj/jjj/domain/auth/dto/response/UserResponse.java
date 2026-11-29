package com.jjj.jjj.domain.auth.dto.response;

import com.jjj.jjj.domain.auth.entity.Member;

import java.time.LocalDateTime;

// 사용자 정보를 응답 형태로 변환하는 DTO
public record UserResponse(
        String id,
        LocalDateTime createdAt
) {
    // 회원 엔티티의 사용자 정보를 응답 DTO로 변환
    public static UserResponse from(Member member) {
        return new UserResponse(member.getUsername(), member.getCreatedAt());
    }
}

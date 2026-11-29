package com.jjj.jjj.domain.health.dto.response;

// 서버 상태 확인 API의 응답 데이터를 표현하는 DTO
public record HealthResponse(
        boolean ok,
        boolean groq
) {
}

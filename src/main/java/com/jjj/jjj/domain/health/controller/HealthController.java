package com.jjj.jjj.domain.health.controller;

import com.jjj.jjj.domain.health.dto.response.HealthResponse;
import com.jjj.jjj.global.response.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/health")
// 서버 상태 확인 요청을 처리하는 컨트롤러
public class HealthController {

    private final boolean groqConfigured;

    public HealthController(@Value("${groq.api-key:}") String groqApiKey) {
        this.groqConfigured = groqApiKey != null && !groqApiKey.isBlank();
    }

    @GetMapping
    // 서버의 상태 정보를 반환
    public ResponseEntity<ApiResponse<HealthResponse>> health() {
        return ResponseEntity.ok(ApiResponse.ok(new HealthResponse(true, groqConfigured)));
    }
}

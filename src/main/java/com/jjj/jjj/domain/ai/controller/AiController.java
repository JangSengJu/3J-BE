package com.jjj.jjj.domain.ai.controller;

import com.jjj.jjj.domain.ai.dto.request.RecommendRequest;
import com.jjj.jjj.domain.ai.dto.request.ReportRequest;
import com.jjj.jjj.domain.ai.dto.response.RecommendResponse;
import com.jjj.jjj.domain.ai.service.AiService;
import com.jjj.jjj.global.response.ApiResponse;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/ai")
// AI 추천 및 보고서 생성 요청을 처리하는 컨트롤러
public class AiController {

    private final AiService aiService;

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    @PostMapping("/recommend")
    // 입력된 예산 및 자원 정보를 바탕으로 AI 추천 결과를 반환
    public ApiResponse<RecommendResponse> recommend(@RequestBody RecommendRequest request) {
        RecommendResponse response = aiService.recommend(request == null ? null : request.input());
        return ApiResponse.ok(response);
    }

    @PostMapping(value = "/report", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    // 보고서 생성을 시작하고 클라이언트에 SSE 연결을 반환
    public SseEmitter report(@RequestBody ReportRequest request) {
        return aiService.report(request);
    }
}

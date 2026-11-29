package com.jjj.jjj.domain.ai.dto.response;

import com.jjj.jjj.domain.ai.dto.AiRecommendation;

import java.util.List;

// AI 추천 API의 응답 데이터를 표현하는 DTO
public record RecommendResponse(
        List<AiRecommendation> recommendations,
        boolean fallback
) {
}

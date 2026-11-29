package com.jjj.jjj.domain.ai.dto.request;

import com.jjj.jjj.domain.ai.dto.AiInput;

// AI 추천 API 요청에서 전달받는 데이터
public record RecommendRequest(
        AiInput input
) {
}

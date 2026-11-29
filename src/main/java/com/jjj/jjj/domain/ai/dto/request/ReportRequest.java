package com.jjj.jjj.domain.ai.dto.request;

import com.jjj.jjj.domain.ai.dto.AiInput;
import com.jjj.jjj.domain.ai.dto.AiRecommendation;

import java.util.List;

// AI 보고서 생성 API 요청에서 전달받는 데이터
public record ReportRequest(
        AiInput input,
        List<AiRecommendation> recommendations
) {
}

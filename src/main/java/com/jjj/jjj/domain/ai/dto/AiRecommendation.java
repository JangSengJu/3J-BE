package com.jjj.jjj.domain.ai.dto;

import java.math.BigDecimal;
import java.util.List;

// AI가 생성한 개별 추천 내용을 표현하는 데이터
public record AiRecommendation(
        String title,
        String target,
        BigDecimal savings,
        List<String> grounds,
        String action,
        String kind
) {
}

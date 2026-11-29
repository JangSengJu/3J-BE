package com.jjj.jjj.domain.ai.dto;

import java.math.BigDecimal;
import java.util.List;

// AI 추천에 필요한 사용자 예산 및 자원 정보를 전달하는 데이터
public record AiInput(
        Integer limit,
        BigDecimal total,
        String purpose,
        List<AiResource> resources
) {
}

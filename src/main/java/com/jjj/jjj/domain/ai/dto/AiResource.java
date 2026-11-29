package com.jjj.jjj.domain.ai.dto;

import java.math.BigDecimal;

// 사용자의 자원 항목과 사용량 정보를 표현하는 데이터
public record AiResource(
        String id,
        String name,
        String type,
        BigDecimal cost,
        String usage,
        String need,
        String meta,
        String note
) {
}

package com.jjj.jjj.domain.budget.dto;

import java.math.BigDecimal;

// 예산에 포함되는 자원 정보를 전달하기 위한 DTO
public record ResourceDto(
        String id,
        String name,
        String type,
        String unit,
        BigDecimal cost,
        String usage,
        String need,
        String meta
) {
}

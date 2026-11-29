package com.jjj.jjj.domain.budget.dto;

import java.util.List;
import java.util.Map;

// 예산 정보를 계층 간 전달하기 위한 DTO
public record BudgetDto(
        List<ResourceDto> resources,
        Integer limit,
        Map<String, String> notes,
        String purpose
) {
}

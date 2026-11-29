package com.jjj.jjj.domain.budget.dto.response;

import com.jjj.jjj.domain.budget.dto.BudgetDto;

// 예산 API의 응답 데이터를 표현하는 DTO
public record BudgetResponse(
        BudgetDto budget
) {
}

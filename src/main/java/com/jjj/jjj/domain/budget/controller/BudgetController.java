package com.jjj.jjj.domain.budget.controller;

import com.jjj.jjj.domain.budget.dto.BudgetDto;
import com.jjj.jjj.domain.budget.dto.response.BudgetResponse;
import com.jjj.jjj.domain.budget.service.BudgetService;
import com.jjj.jjj.global.response.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/budget")
@RequiredArgsConstructor
// 예산 조회 및 저장 요청을 처리하는 컨트롤러
public class BudgetController {

    private final BudgetService budgetService;

    @GetMapping
    // 회원 식별자로 예산 정보를 조회
    public ResponseEntity<ApiResponse<BudgetResponse>> getBudget(Authentication authentication) {
        Long memberId = Long.valueOf(authentication.getName());

        return ResponseEntity.ok(ApiResponse.ok(new BudgetResponse(budgetService.getBudget(memberId))));
    }

    @PutMapping
    // 요청 데이터를 정규화한 뒤 회원의 예산 정보를 저장
    public ResponseEntity<ApiResponse<BudgetResponse>> saveBudget(
            Authentication authentication,
            @RequestBody BudgetDto request
    ) {
        Long memberId = Long.valueOf(authentication.getName());

        return ResponseEntity.ok(ApiResponse.ok(new BudgetResponse(budgetService.saveBudget(memberId, request))));
    }
}

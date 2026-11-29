package com.jjj.jjj.domain.budget.repository;

import com.jjj.jjj.domain.budget.entity.Budget;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

// 예산 엔티티의 데이터베이스 접근 기능을 제공하는 레포지토리
public interface BudgetRepository extends JpaRepository<Budget, Long> {

    Optional<Budget> findByMemberId(Long memberId);
}

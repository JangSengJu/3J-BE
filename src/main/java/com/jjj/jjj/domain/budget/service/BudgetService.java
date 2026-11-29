package com.jjj.jjj.domain.budget.service;

import com.jjj.jjj.domain.budget.dto.BudgetDto;
import com.jjj.jjj.domain.budget.dto.ResourceDto;
import com.jjj.jjj.domain.budget.entity.Budget;
import com.jjj.jjj.domain.budget.entity.BudgetResource;
import com.jjj.jjj.domain.budget.repository.BudgetRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
// 예산 조회 및 저장, 입력 데이터 정규화 로직을 담당하는 서비스
public class BudgetService {

    private static final int MAX_RESOURCES = 200;
    private static final int MAX_NOTES = 200;
    private static final int MAX_NAME = 120;
    private static final int MAX_TEXT = 120;
    private static final int MAX_META = 200;
    private static final int MAX_NOTE = 500;
    private static final int MAX_PURPOSE = 1000;
    private static final BigDecimal MAX_COST = new BigDecimal("9999999999.99");

    private static final Set<String> UNITS = Set.of(
            "hour", "lcu_hour", "month", "gb_month", "gb_transfer",
            "gb_second", "million_requests", "request"
    );

    private final BudgetRepository budgetRepository;

    @Transactional(readOnly = true)
    // 회원 식별자로 예산 정보를 조회
    public BudgetDto getBudget(Long memberId) {
        return budgetRepository.findByMemberId(memberId)
                .map(this::toDto)
                .orElseGet(BudgetService::emptyBudget);
    }

    @Transactional
    // 요청 데이터를 정규화한 뒤 회원의 예산 정보를 저장
    public BudgetDto saveBudget(Long memberId, BudgetDto request) {
        Budget budget = budgetRepository.findByMemberId(memberId)
                .orElseGet(() -> Budget.create(memberId));

        int limit = normalizeLimit(request.limit(), budget.getLimit());
        String purpose = defaultIfNull(normalizeText(request.purpose(), MAX_PURPOSE), "");
        List<BudgetResource> resources = normalizeResources(request.resources());
        Map<String, String> notes = normalizeNotes(request.notes());

        budget.update(limit, purpose, resources, notes);
        budgetRepository.save(budget);

        // 예산 엔티티를 DTO로 변환
        return toDto(budget);
    }

    // 자원 목록의 항목을 검증하고 엔티티 목록으로 변환
    private List<BudgetResource> normalizeResources(List<ResourceDto> resources) {
        if (resources == null) {
            return List.of();
        }

        List<BudgetResource> normalized = new ArrayList<>();
        for (ResourceDto resource : resources) {
            if (normalized.size() >= MAX_RESOURCES) {
                break;
            }
            if (resource == null) {
                continue;
            }

            String name = normalizeText(resource.name(), MAX_NAME);
            if (name == null) {
                continue;
            }

            String id = normalizeText(resource.id(), MAX_TEXT);
            if (id == null) {
                id = "r-" + (normalized.size() + 1);
            }

            normalized.add(BudgetResource.of(
                    id,
                    name,
                    // 값이 null인 경우 지정한 기본값을 반환
                    defaultIfNull(normalizeText(resource.type(), MAX_TEXT), "기타"),
                    // 자원 단위 문자열을 정규화
                    normalizeUnit(resource.unit()),
                    // 자원 비용 값을 검증하고 정규화
                    normalizeCost(resource.cost()),
                    // 값이 null인 경우 지정한 기본값을 반환
                    defaultIfNull(normalizeText(resource.usage(), MAX_TEXT), "미상"),
                    // 값이 null인 경우 지정한 기본값을 반환
                    defaultIfNull(normalizeText(resource.need(), MAX_TEXT), "미상"),
                    // 값이 null인 경우 지정한 기본값을 반환
                    defaultIfNull(normalizeText(resource.meta(), MAX_META), "")
            ));
        }
        return normalized;
    }

    // 예산 메모 정보를 정규화
    private Map<String, String> normalizeNotes(Map<String, String> notes) {
        Map<String, String> normalized = new LinkedHashMap<>();
        if (notes == null) {
            return normalized;
        }

        for (Map.Entry<String, String> entry : notes.entrySet()) {
            if (normalized.size() >= MAX_NOTES) {
                break;
            }

            String normalizedKey = normalizeText(entry.getKey(), MAX_NAME);
            if (normalizedKey == null) {
                continue;
            }
            normalized.put(normalizedKey, defaultIfNull(normalizeText(entry.getValue(), MAX_NOTE), ""));
        }
        return normalized;
    }

    // 예산 한도 값을 검증하고 기본값을 적용
    private int normalizeLimit(Integer limit, int fallback) {
        if (limit == null || limit <= 0) {
            return fallback;
        }
        return limit;
    }

    // 자원 단위 문자열을 정규화
    private String normalizeUnit(String unit) {
        String normalized = normalizeText(unit, 40);
        if (normalized == null || !UNITS.contains(normalized)) {
            return "month";
        }
        return normalized;
    }

    // 자원 비용 값을 검증하고 정규화
    private BigDecimal normalizeCost(BigDecimal cost) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        if (cost == null) {
            return zero;
        }

        BigDecimal rounded = cost.setScale(2, RoundingMode.HALF_UP);
        if (rounded.abs().compareTo(MAX_COST) > 0) {
            return zero;
        }
        return rounded;
    }

    // 문자열의 공백과 길이를 정리
    private static String normalizeText(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    // 값이 null인 경우 지정한 기본값을 반환
    private static String defaultIfNull(String value, String fallback) {
        return value == null ? fallback : value;
    }

    // 예산 엔티티를 DTO로 변환
    private BudgetDto toDto(Budget budget) {
        List<ResourceDto> resources = budget.getResources().stream()
                .map(resource -> new ResourceDto(
                        resource.getId(),
                        resource.getName(),
                        resource.getType(),
                        resource.getUnit(),
                        resource.getCost(),
                        resource.getUsage(),
                        resource.getNeed(),
                        resource.getMeta()
                ))
                .toList();

        return new BudgetDto(
                resources,
                budget.getLimit(),
                new LinkedHashMap<>(budget.getNotes()),
                budget.getPurpose()
        );
    }

    // 저장된 예산이 없을 때 반환할 기본 예산 DTO를 생성
    private static BudgetDto emptyBudget() {
        return new BudgetDto(List.of(), Budget.DEFAULT_LIMIT, Map.of(), "");
    }
}

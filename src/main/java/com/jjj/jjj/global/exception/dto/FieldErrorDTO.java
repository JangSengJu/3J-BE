package com.jjj.jjj.global.exception.dto;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
// 여러 필드의 유효성 검사 오류 정보를 묶어 전달하는 DTO
public record FieldErrorDTO<T>(
        int status,
        String code,
        String message,
        List<FieldDTO> details,
        Instant timestamp
) {
}
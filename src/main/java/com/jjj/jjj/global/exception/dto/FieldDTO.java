package com.jjj.jjj.global.exception.dto;

// 유효성 검사에서 오류가 발생한 필드와 메시지를 표현하는 DTO
public record FieldDTO(
        String field,
        String message
) {
}

package com.jjj.jjj.global.exception.dto;

import com.jjj.jjj.global.exception.ErrorCode;
import lombok.Builder;

import java.time.Instant;

@Builder
// API 오류 응답에 포함할 기본 오류 정보를 표현하는 DTO
public record ErrorDTO(
        int status,
        String code,
        String message,
        Instant timestamp
) {
    // 오류 코드 정보를 기본 오류 응답 DTO로 변환
    public static ErrorDTO from(ErrorCode errorCode) {
        return new ErrorDTO(
            errorCode.getStatusCode(),
            errorCode.getErrorCode(),
            errorCode.getErrorMessage(),
            Instant.now()
        );
    }

}
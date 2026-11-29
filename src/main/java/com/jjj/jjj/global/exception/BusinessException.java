package com.jjj.jjj.global.exception;

import lombok.Getter;

@Getter
// 서비스 로직에서 발생하는 비즈니스 예외를 표현하는 클래스
public class BusinessException extends RuntimeException {

    private final ErrorCode errorCode;

    public BusinessException(ErrorCode errorCode) {
        super(errorCode.getErrorMessage());
        this.errorCode = errorCode;
    }

    public BusinessException(ErrorCode errorCode, String description) {
        super(description);
        this.errorCode = errorCode;
    }
}
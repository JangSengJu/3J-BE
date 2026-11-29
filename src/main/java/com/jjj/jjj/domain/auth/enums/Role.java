package com.jjj.jjj.domain.auth.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
// 회원에게 부여할 수 있는 권한 종류를 정의하는 열거형
public enum Role {
    USER("USER"),
    ADMIN("ADMIN");

    private final String key;
}

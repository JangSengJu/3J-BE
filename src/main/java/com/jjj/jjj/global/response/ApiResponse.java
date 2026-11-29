package com.jjj.jjj.global.response;

// API 성공 및 실패 응답의 공통 구조를 정의하는 레코드
public record ApiResponse<T>(
        boolean success,
        T data,
        T error
) {
    // 성공 상태와 전달받은 데이터를 포함한 API 응답을 생성
    public static <T> ApiResponse<T> ok(T data) {
        return new ApiResponse<>(true, data, null);
    }

    // 성공 상태를 포함하고 데이터는 비워 둔 API 응답을 생성
    public static <T> ApiResponse<T> ok() {
        return new ApiResponse<>(true, null, null);
    }

    // 실패 상태와 오류 정보를 포함한 API 응답을 생성
    public static <T> ApiResponse<T> fail(T error) {
        return new ApiResponse<>(false, null, error);
    }
}

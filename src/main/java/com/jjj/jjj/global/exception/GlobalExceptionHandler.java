package com.jjj.jjj.global.exception;

import com.jjj.jjj.global.exception.dto.ErrorDTO;
import com.jjj.jjj.global.exception.dto.FieldDTO;
import com.jjj.jjj.global.exception.dto.FieldErrorDTO;
import com.jjj.jjj.global.response.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.messaging.handler.annotation.support.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;

@RestControllerAdvice
// 애플리케이션 전역에서 발생한 예외를 공통 API 응답으로 변환하는 클래스
public class GlobalExceptionHandler {
    @ExceptionHandler(MethodArgumentNotValidException.class)
    // DTO 필드 유효성 검사 오류를 필드별 오류 응답으로 변환
    public ResponseEntity<ApiResponse<FieldErrorDTO<FieldDTO>>> handleValidException(MethodArgumentNotValidException e) {
        ErrorCode errorCode = ErrorCode.NOT_VALID_DTO_ERR;
        List<FieldDTO> details = e.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fieldError -> new FieldDTO(
                        fieldError.getField(),
                        fieldError.getDefaultMessage()
                ))
                .toList();

        ApiResponse<FieldErrorDTO<FieldDTO>> response = ApiResponse.fail(
                new FieldErrorDTO<>(
                        errorCode.getStatusCode(),
                        errorCode.getErrorCode(),
                        errorCode.getErrorMessage(),
                        details,
                        Instant.now()
                )
        );
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(DateTimeParseException.class)
    // 날짜 및 시간 형식 변환 오류를 공통 오류 응답으로 변환
    public ResponseEntity<ApiResponse<ErrorDTO>> handleDateTimeParseException(DateTimeParseException e) {
        ErrorCode errorCode = ErrorCode.NOT_VALID_DTO_ERR;

        ApiResponse<ErrorDTO> response = ApiResponse.fail(ErrorDTO.from(errorCode));
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    // 요청 파라미터 타입 불일치 오류를 공통 오류 응답으로 변환
    public ResponseEntity<ApiResponse<ErrorDTO>> handleMethodArgumentTypeMismatchException(MethodArgumentTypeMismatchException e) {
        ErrorCode errorCode = ErrorCode.NOT_VALID_DTO_ERR;

        ApiResponse<ErrorDTO> response = ApiResponse.fail(ErrorDTO.from(errorCode));
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    // 요청 본문을 읽거나 역직렬화하지 못한 오류를 공통 오류 응답으로 변환
    public ResponseEntity<ApiResponse<ErrorDTO>> handleHttpMessageNotReadableException(HttpMessageNotReadableException e) {
        ErrorCode errorCode = ErrorCode.NOT_VALID_DTO_ERR;

        ApiResponse<ErrorDTO> response = ApiResponse.fail(ErrorDTO.from(errorCode));
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(BusinessException.class)
    // 비즈니스 예외에 포함된 오류 코드를 공통 오류 응답으로 변환
    public ResponseEntity<ApiResponse<ErrorDTO>> handleBusinessException(BusinessException e) {
        ErrorCode errorCode = e.getErrorCode();
        ApiResponse<ErrorDTO> response = ApiResponse.fail(ErrorDTO.from(errorCode));
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    // 존재하지 않는 리소스 요청을 공통 오류 응답으로 변환
    public ResponseEntity<ApiResponse<ErrorDTO>> handleNoResourceFoundException(
            NoResourceFoundException e
    ) {
        ErrorCode errorCode = ErrorCode.NOT_FOUND;

        ApiResponse<ErrorDTO> response = ApiResponse.fail(ErrorDTO.from(errorCode));
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }

    @ExceptionHandler(Exception.class)
    // 별도로 처리되지 않은 예외를 서버 내부 오류 응답으로 변환
    public ResponseEntity<ApiResponse<ErrorDTO>> handleException(Exception e) {
        ErrorCode errorCode = ErrorCode.INTERNAL_SERVER_ERR;
        ApiResponse<ErrorDTO> response = ApiResponse.fail(ErrorDTO.from(errorCode));
        return ResponseEntity
                .status(errorCode.getStatusCode())
                .body(response);
    }
}
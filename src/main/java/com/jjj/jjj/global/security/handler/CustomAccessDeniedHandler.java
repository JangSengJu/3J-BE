package com.jjj.jjj.global.security.handler;

import java.io.IOException;

import com.jjj.jjj.global.exception.ErrorCode;
import com.jjj.jjj.global.exception.dto.ErrorDTO;
import com.jjj.jjj.global.response.ApiResponse;
import tools.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Component
@RequiredArgsConstructor
// 인증은 되었지만 권한이 부족한 요청의 응답을 처리하는 클래스
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    // 인가가 되지 않음
    @Override
    // 인가 실패에 대한 HTTP 403 응답을 JSON 형식으로 작성
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException exception
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        ApiResponse<ErrorDTO> errorResponse = ApiResponse.fail(ErrorDTO.from(ErrorCode.FORBIDDEN));

        response.getWriter().write(
                objectMapper.writeValueAsString(errorResponse)
        );
    }
}
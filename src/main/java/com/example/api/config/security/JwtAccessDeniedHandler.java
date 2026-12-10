package com.example.api.config.security;

import com.example.api.common.response.ErrorResponse;
import com.example.api.common.type.ApiStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * 권한이 없는 요청에 403 오류 응답을 내려주는 핸들러
 */
@Component
@Slf4j
public class JwtAccessDeniedHandler implements AccessDeniedHandler {

  /**
   * 권한 거부 시 호출되는 메서드
   *
   * @param request               HttpServletRequest 객체
   * @param response              HttpServletResponse 객체
   * @param accessDeniedException 권한 거부 예외 객체
   * @throws IOException 입출력 예외
   */
  @Override
  public void handle(
      HttpServletRequest request,
      HttpServletResponse response,
      AccessDeniedException accessDeniedException)
      throws IOException {
    log.error("No Authorization Request URI: {}", request.getRequestURI(), accessDeniedException);
    response.setStatus(ApiStatus.PERMISSION_FORBIDDEN.getHttpStatus().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    new ObjectMapper().writeValue(response.getWriter(), ErrorResponse.of(
        ApiStatus.PERMISSION_FORBIDDEN, request.getMethod(), request.getRequestURI()));
  }
}

package com.example.api.config.security;

import com.example.api.common.response.ErrorResponse;
import com.example.api.common.type.ApiStatus;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

/**
 * 인증되지 않은 요청에 401 오류 응답을 내려주는 진입점
 */
@Component
@Slf4j
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

  /**
   * 인증 실패 시 호출되는 메서드
   *
   * @param request       HttpServletRequest 객체
   * @param response      HttpServletResponse 객체
   * @param authException 인증 예외 객체
   * @throws IOException 입출력 예외
   */
  @Override
  public void commence(
      HttpServletRequest request,
      HttpServletResponse response,
      AuthenticationException authException) throws IOException {
    log.error("Not Authentication Request URI: {}", request.getRequestURI(), authException);
    response.setStatus(ApiStatus.AUTH_UNAUTHORIZED.getHttpStatus().value());
    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
    response.setCharacterEncoding("UTF-8");
    new ObjectMapper().writeValue(response.getWriter(), ErrorResponse.of(
        ApiStatus.AUTH_UNAUTHORIZED, request.getMethod(), request.getRequestURI()));
  }
}

package com.example.api.auth.controller;

import com.example.api.auth.dto.AuthDto;
import com.example.api.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 인증 API 문서 (Swagger)
 */
@Tag(name = "인증 API", description = "회원가입, 로그인")
public interface AuthControllerDocs {

  /**
   * 회원가입
   *
   * @param request 회원가입 요청
   * @return 성공 응답
   */
  @Operation(summary = "회원가입", description = "이미 가입된 이메일이면 MEMBER_EMAIL_DUPLICATED(409)")
  BaseResponse<Void> register(AuthDto.RegisterRequest request);

  /**
   * 로그인
   *
   * @param request 로그인 요청
   * @return 액세스 토큰
   */
  @Operation(
      summary = "로그인",
      description = "이메일이 없거나 비밀번호가 틀리면 AUTH_LOGIN_FAILED(401)")
  BaseResponse<AuthDto.TokenResponse> login(AuthDto.LoginRequest request);
}

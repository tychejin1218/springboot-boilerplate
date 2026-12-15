package com.example.api.auth.controller;

import com.example.api.auth.dto.AuthDto;
import com.example.api.common.dto.CustomUser;
import com.example.api.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * 인증 API 문서 (Swagger)
 */
@Tag(name = "인증 API", description = "회원가입, 로그인, 토큰 재발급, 로그아웃")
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
   * @return 액세스 토큰, 리프레시 토큰
   */
  @Operation(
      summary = "로그인",
      description = "이메일이 없거나 비밀번호가 틀리면 AUTH_LOGIN_FAILED(401)")
  BaseResponse<AuthDto.TokenResponse> login(AuthDto.LoginRequest request);

  /**
   * 토큰 재발급
   *
   * @param request 재발급 요청
   * @return 새 액세스 토큰, 새 리프레시 토큰
   */
  @Operation(
      summary = "토큰 재발급",
      description = "리프레시 토큰으로 새 토큰을 받는다. 리프레시 토큰도 새 값으로 바뀌며 이전 값은 쓸 수 없다. "
          + "유효하지 않으면 AUTH_UNAUTHORIZED(401)")
  BaseResponse<AuthDto.TokenResponse> refresh(AuthDto.RefreshRequest request);

  /**
   * 로그아웃
   *
   * @param user 로그인 회원
   * @return 성공 응답
   */
  @Operation(summary = "로그아웃", description = "보관한 리프레시 토큰을 지운다. 이후 재발급은 다시 로그인해야 한다.")
  BaseResponse<Void> logout(@Parameter(hidden = true) CustomUser user);
}

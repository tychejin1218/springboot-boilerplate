package com.example.api.auth.controller;

import com.example.api.auth.dto.AuthDto;
import com.example.api.auth.service.AuthService;
import com.example.api.common.dto.CustomUser;
import com.example.api.common.response.BaseResponse;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.User;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * 인증 컨트롤러
 */
@Slf4j
@RequiredArgsConstructor
@RestController
public class AuthController implements AuthControllerDocs {

  private final AuthService authService;

  @Override
  @PostMapping("/auth/register")
  public BaseResponse<Void> register(
      @RequestBody @Valid AuthDto.RegisterRequest request) {
    authService.register(request);
    return BaseResponse.ok();
  }

  @Override
  @PostMapping("/auth/login")
  public BaseResponse<AuthDto.TokenResponse> login(
      @RequestBody @Valid AuthDto.LoginRequest request) {
    return BaseResponse.ok(authService.login(request));
  }

  @Override
  @PostMapping("/auth/token/refresh")
  public BaseResponse<AuthDto.TokenResponse> refresh(
      @RequestBody @Valid AuthDto.RefreshRequest request) {
    return BaseResponse.ok(authService.refresh(request));
  }

  @Override
  @PostMapping("/auth/logout")
  public BaseResponse<Void> logout(@AuthenticationPrincipal CustomUser user) {
    authService.logout(user.getMember().getId());
    return BaseResponse.ok();
  }

  /**
   * 관리자 권한 확인용 예제
   *
   * @param user 토큰에서 추출한 인증 정보
   * @return "admin"
   */
  @Hidden
  @GetMapping("/admin")
  public BaseResponse<String> admin(@AuthenticationPrincipal User user) {
    log.debug("user : {}", user);
    return BaseResponse.ok("admin");
  }

  /**
   * 사용자 권한 확인용 예제
   *
   * @param user 토큰에서 추출한 인증 정보
   * @return "user"
   */
  @Hidden
  @GetMapping("/user")
  public BaseResponse<String> user(@AuthenticationPrincipal User user) {
    log.debug("user : {}", user);
    return BaseResponse.ok("user");
  }
}

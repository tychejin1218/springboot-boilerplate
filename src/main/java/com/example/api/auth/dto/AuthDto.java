package com.example.api.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 인증 요청·응답 DTO
 */
public class AuthDto {

  /**
   * 토큰 응답
   */
  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "토큰 응답")
  public static class TokenResponse {

    @Schema(description = "액세스 토큰 (Bearer)", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String accessToken;

    @Schema(description = "리프레시 토큰 (재발급용)", example = "eyJhbGciOiJIUzI1NiJ9...")
    private String refreshToken;

    /**
     * 토큰 응답 생성
     *
     * @param accessToken  액세스 토큰
     * @param refreshToken 리프레시 토큰
     * @return TokenResponse
     */
    public static TokenResponse of(String accessToken, String refreshToken) {
      return TokenResponse.builder()
          .accessToken(accessToken)
          .refreshToken(refreshToken)
          .build();
    }
  }

  /**
   * 토큰 재발급 요청
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "토큰 재발급 요청")
  public static class RefreshRequest {

    @Schema(description = "로그인 또는 재발급으로 받은 리프레시 토큰", example = "eyJhbGciOiJIUzI1NiJ9...")
    @NotBlank(message = "리프레시 토큰을 입력해주세요.")
    private String refreshToken;
  }

  /**
   * 로그인 요청
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "로그인 요청")
  public static class LoginRequest {

    @Schema(description = "이메일", example = "tester@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    @Schema(description = "비밀번호", example = "password1!")
    @NotBlank(message = "비밀번호를 입력해주세요.")
    private String password;
  }

  /**
   * 회원가입 요청
   */
  @Getter
  @Setter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor
  @Schema(description = "회원가입 요청")
  public static class RegisterRequest {

    @Schema(description = "이메일 (유일값)", example = "tester@example.com")
    @NotBlank(message = "이메일을 입력해주세요.")
    @Email(message = "이메일 형식이 올바르지 않습니다.")
    private String email;

    @Schema(description = "이름", example = "테스터")
    @NotBlank(message = "이름을 입력해주세요.")
    private String name;

    @Schema(description = "비밀번호 (8자 이상)", example = "password1!")
    @NotBlank(message = "비밀번호를 입력해주세요.")
    @Size(min = 8, message = "비밀번호는 8자 이상이어야 합니다.")
    private String password;
  }
}

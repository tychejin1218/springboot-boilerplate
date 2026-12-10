package com.example.api.auth.service;

import com.example.api.auth.dto.AuthDto;
import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.config.security.JwtTokenProvider;
import com.example.api.domain.entity.Member;
import com.example.api.domain.repository.MemberRepository;
import java.util.Arrays;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 인증 서비스 (회원가입, 로그인)
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AuthService {

  private static final String DEFAULT_ROLE = "ROLE_USER";

  private final MemberRepository memberRepository;
  private final JwtTokenProvider jwtTokenProvider;
  private final PasswordEncoder passwordEncoder;

  /**
   * 회원가입
   *
   * @param request 회원가입 요청 (이메일, 이름, 비밀번호)
   */
  @Transactional
  public void register(AuthDto.RegisterRequest request) {

    if (memberRepository.findByEmail(request.getEmail()).isPresent()) {
      throw new ApiException(ApiStatus.MEMBER_EMAIL_DUPLICATED);
    }

    memberRepository.save(Member.builder()
        .email(request.getEmail())
        .name(request.getName())
        .password(passwordEncoder.encode(request.getPassword()))
        .role(DEFAULT_ROLE)
        .build());
  }

  /**
   * 로그인
   *
   * <p>이메일이 없을 때와 비밀번호가 틀렸을 때 같은 코드로 응답해 가입 여부를 드러내지 않는다.
   *
   * @param request 로그인 요청 (이메일, 비밀번호)
   * @return 액세스 토큰
   */
  @Transactional(readOnly = true)
  public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {

    Member member = memberRepository.findByEmail(request.getEmail())
        .orElseThrow(() -> new ApiException(ApiStatus.AUTH_LOGIN_FAILED));

    if (!passwordEncoder.matches(request.getPassword(), member.getPassword())) {
      throw new ApiException(ApiStatus.AUTH_LOGIN_FAILED);
    }

    return AuthDto.TokenResponse.of(jwtTokenProvider.createToken(
        member.getEmail(),
        Arrays.stream(member.getRole().split(",")).toList()));
  }
}

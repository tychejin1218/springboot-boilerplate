package com.example.api.auth.service;

import com.example.api.auth.dto.AuthDto;
import com.example.api.common.component.RedisComponent;
import com.example.api.common.constants.Constants;
import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.config.security.JwtTokenProvider;
import com.example.api.domain.entity.Member;
import com.example.api.domain.repository.MemberRepository;
import java.util.Arrays;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 인증 서비스 (회원가입, 로그인, 토큰 재발급, 로그아웃)
 *
 * <p>리프레시 토큰은 회원별로 Redis 에 하나만 보관한다. 재발급하면 새 값으로 바뀌어 이전 토큰은 쓸 수 없고,
 * 로그아웃하면 지워진다.
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class AuthService {

  private static final String DEFAULT_ROLE = "ROLE_USER";
  private static final String REFRESH_TOKEN_KEY_PREFIX = Constants.BP_CACHE_PREFIX + "auth:refresh:";

  private final MemberRepository memberRepository;
  private final JwtTokenProvider jwtTokenProvider;
  private final PasswordEncoder passwordEncoder;
  private final RedisComponent redisComponent;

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
   * @return 액세스 토큰, 리프레시 토큰
   */
  @Transactional(readOnly = true)
  public AuthDto.TokenResponse login(AuthDto.LoginRequest request) {

    Member member = memberRepository.findByEmail(request.getEmail())
        .orElseThrow(() -> new ApiException(ApiStatus.AUTH_LOGIN_FAILED));

    if (!passwordEncoder.matches(request.getPassword(), member.getPassword())) {
      throw new ApiException(ApiStatus.AUTH_LOGIN_FAILED);
    }

    return issueTokens(member);
  }

  /**
   * 토큰 재발급
   *
   * <p>Redis 에 보관한 값과 같은 리프레시 토큰만 받는다. 성공하면 리프레시 토큰도 새로 발급해 교체한다.
   *
   * @param request 재발급 요청 (리프레시 토큰)
   * @return 새 액세스 토큰, 새 리프레시 토큰
   */
  @Transactional(readOnly = true)
  public AuthDto.TokenResponse refresh(AuthDto.RefreshRequest request) {

    String email = jwtTokenProvider.getRefreshTokenSubject(request.getRefreshToken());
    Member member = memberRepository.findByEmail(email)
        .orElseThrow(() -> new ApiException(ApiStatus.AUTH_UNAUTHORIZED));

    String storedToken = redisComponent.getStringValue(refreshTokenKey(member.getId()));
    if (!request.getRefreshToken().equals(storedToken)) {
      throw new ApiException(ApiStatus.AUTH_UNAUTHORIZED);
    }

    return issueTokens(member);
  }

  /**
   * 로그아웃
   *
   * <p>보관한 리프레시 토큰을 지운다. 이미 발급된 액세스 토큰은 만료될 때까지 유효하다.
   *
   * @param memberId 로그인 회원 아이디
   */
  public void logout(Long memberId) {
    redisComponent.deleteKey(refreshTokenKey(memberId));
  }

  /**
   * 액세스·리프레시 토큰을 발급하고 리프레시 토큰을 Redis 에 보관
   *
   * @param member 회원
   * @return 토큰 응답
   */
  private AuthDto.TokenResponse issueTokens(Member member) {
    String accessToken = jwtTokenProvider.createToken(
        member.getEmail(),
        Arrays.stream(member.getRole().split(",")).toList());
    String refreshToken = jwtTokenProvider.createRefreshToken(member.getEmail());

    redisComponent.setStringValue(
        refreshTokenKey(member.getId()),
        refreshToken,
        jwtTokenProvider.getRefreshTokenValidity().toSeconds(),
        TimeUnit.SECONDS);

    return AuthDto.TokenResponse.of(accessToken, refreshToken);
  }

  private String refreshTokenKey(Long memberId) {
    return REFRESH_TOKEN_KEY_PREFIX + memberId;
  }
}

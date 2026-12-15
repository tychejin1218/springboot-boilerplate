package com.example.api.config.security;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.Jwts.SIG;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKey;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Component;

/**
 * JWT 생성·검증·인증 정보 추출
 *
 * <p>액세스 토큰과 리프레시 토큰은 {@code type} 클레임으로 구분한다.
 * 리프레시 토큰을 Authorization 헤더에 넣어도 API 를 호출할 수 없고,
 * 액세스 토큰으로는 토큰을 재발급받을 수 없다.
 */
@Slf4j
@Component
public class JwtTokenProvider {

  private static final String CLAIM_ROLES = "roles";
  private static final String CLAIM_TYPE = "type";
  private static final String TYPE_ACCESS = "access";
  private static final String TYPE_REFRESH = "refresh";

  private final UserDetailsService userDetailsService;
  private final SecretKey secretKey;
  private final Duration accessTokenValidity;

  /** 리프레시 토큰 유효 기간 (Redis 보관 기간으로도 쓴다) */
  @Getter
  private final Duration refreshTokenValidity;

  public JwtTokenProvider(
      UserDetailsService userDetailsService,
      @Value("${jwt.secret-key}") String secretKey,
      @Value("${jwt.access-token-validity:5m}") Duration accessTokenValidity,
      @Value("${jwt.refresh-token-validity:14d}") Duration refreshTokenValidity) {
    this.userDetailsService = userDetailsService;
    this.secretKey = Keys.hmacShaKeyFor(Decoders.BASE64URL.decode(secretKey));
    this.accessTokenValidity = accessTokenValidity;
    this.refreshTokenValidity = refreshTokenValidity;
  }

  /**
   * 액세스 토큰 생성
   *
   * @param subject 회원을 식별할 수 있는 유일한 값(Email)
   * @param roles   회원 권한(ROLE_ADMIN, ROLE_USER)
   * @return 생성된 액세스 토큰
   */
  public String createToken(String subject, List<String> roles) {
    Instant now = Instant.now();
    return Jwts.builder()
        .subject(subject)
        .claim(CLAIM_ROLES, roles)
        .claim(CLAIM_TYPE, TYPE_ACCESS)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(accessTokenValidity)))
        .signWith(secretKey, SIG.HS256)
        .compact();
  }

  /**
   * 리프레시 토큰 생성
   *
   * <p>같은 회원에게 같은 초에 두 번 발급해도 값이 달라지도록 임의의 ID(jti)를 넣는다.
   *
   * @param subject 회원을 식별할 수 있는 유일한 값(Email)
   * @return 생성된 리프레시 토큰
   */
  public String createRefreshToken(String subject) {
    Instant now = Instant.now();
    return Jwts.builder()
        .id(UUID.randomUUID().toString())
        .subject(subject)
        .claim(CLAIM_TYPE, TYPE_REFRESH)
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plus(refreshTokenValidity)))
        .signWith(secretKey, SIG.HS256)
        .compact();
  }

  /**
   * Request의 Header에서 JWT 토큰 추출 - Authorization: Bearer JWT 토큰
   *
   * @param request HttpServletRequest 요청 객체
   * @return 추출된 JWT 토큰, 토큰이 없거나 Bearer로 시작하지 않으면 null 반환
   */
  public String getResolveToken(HttpServletRequest request) {
    String bearerToken = request.getHeader("Authorization");
    if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
      return bearerToken.substring(7);
    }
    return null;
  }

  /**
   * 액세스 토큰의 유효성 확인 (서명, 만료, 토큰 종류)
   *
   * @param token JWT 토큰
   * @return 유효한 액세스 토큰인지 여부
   */
  public boolean validateToken(String token) {
    try {
      return TYPE_ACCESS.equals(parseClaims(token).get(CLAIM_TYPE, String.class));
    } catch (JwtException | IllegalArgumentException e) {
      return false;
    }
  }

  /**
   * 리프레시 토큰에서 subject 추출
   *
   * @param token 리프레시 토큰
   * @return subject (Email)
   * @throws ApiException 서명·만료가 유효하지 않거나 리프레시 토큰이 아니면 AUTH_UNAUTHORIZED
   */
  public String getRefreshTokenSubject(String token) {
    try {
      Claims claims = parseClaims(token);
      if (TYPE_REFRESH.equals(claims.get(CLAIM_TYPE, String.class))) {
        return claims.getSubject();
      }
    } catch (JwtException | IllegalArgumentException e) {
      log.debug("getRefreshTokenSubject: {}", e.getMessage());
    }
    throw new ApiException(ApiStatus.AUTH_UNAUTHORIZED);
  }

  /**
   * JWT 토큰으로부터 인증 정보 추출
   *
   * @param token JWT 토큰
   * @return Authentication 추출된 인증 정보
   */
  public Authentication getAuthentication(String token) {
    UserDetails userDetails = userDetailsService.loadUserByUsername(getSubject(token));
    log.debug("userDetails : {}", userDetails);
    return new UsernamePasswordAuthenticationToken(userDetails, "", userDetails.getAuthorities());
  }

  /**
   * JWT 토큰으로부터 subject 추출
   *
   * @param token JWT 토큰
   * @return 추출된 subject (예: Email)
   */
  public String getSubject(String token) {
    return parseClaims(token).getSubject();
  }

  /**
   * 서명과 만료를 검증하고 클레임을 꺼낸다
   *
   * @param token JWT 토큰
   * @return 클레임
   */
  private Claims parseClaims(String token) {
    return Jwts.parser()
        .verifyWith(secretKey)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}

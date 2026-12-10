package com.example.api.common.service;

import com.example.api.common.dto.CustomUser;
import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Member;
import com.example.api.domain.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

/**
 * 이메일로 회원을 조회해 Spring Security 사용자 정보로 변환하는 서비스
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class CustomUserDetailService implements UserDetailsService {

  private final MemberRepository memberRepository;

  @Override
  public UserDetails loadUserByUsername(String email) {
    Member member = memberRepository.findByEmail(email)
        .orElseThrow(() -> new ApiException(ApiStatus.AUTH_UNAUTHORIZED));
    log.debug("member : {}", member);
    return new CustomUser(member);
  }
}

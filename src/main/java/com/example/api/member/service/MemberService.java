package com.example.api.member.service;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Member;
import com.example.api.domain.repository.MemberRepository;
import com.example.api.member.dto.MemberDto;
import com.example.api.member.repository.MemberQueryRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 회원 서비스
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class MemberService {

  private static final String DEFAULT_ROLE = "ROLE_USER";

  private final MemberRepository memberRepository;
  private final MemberQueryRepository memberQueryRepository;
  private final PasswordEncoder passwordEncoder;

  /**
   * 회원 목록 조회
   *
   * @param memberRequest 검색 조건
   * @return 회원 목록
   */
  @Transactional(readOnly = true)
  public List<MemberDto.Response> getMemberList(MemberDto.Request memberRequest) {
    return memberQueryRepository.selectMemberList(memberRequest);
  }

  /**
   * 페이징 적용된 회원 목록 조회
   *
   * @param pageRequest 검색 및 페이징 조건
   * @return 회원 목록
   */
  @Transactional(readOnly = true)
  public Page<MemberDto.Response> getPagedMemberList(MemberDto.PageRequest pageRequest) {
    return memberQueryRepository.selectPagedMemberList(pageRequest);
  }

  /**
   * 특정 회원 조회
   *
   * @param id 회원 아이디
   * @return 회원 정보
   */
  @Transactional(readOnly = true)
  public MemberDto.Response getMember(Long id) {
    return MemberDto.Response.from(getMemberEntity(id));
  }

  /**
   * 회원 추가
   *
   * <p>비밀번호는 암호화해 저장하고, 권한은 ROLE_USER 로 준다.
   *
   * @param insertMemberRequest 추가할 회원 정보
   * @return 추가된 회원 정보
   */
  @Transactional
  public MemberDto.Response insertMember(MemberDto.InsertRequest insertMemberRequest) {

    memberRepository.findByEmail(insertMemberRequest.getEmail())
        .ifPresent(m -> {
          throw new ApiException(ApiStatus.MEMBER_EMAIL_DUPLICATED);
        });

    Member memberEntity = Member.builder()
        .email(insertMemberRequest.getEmail())
        .name(insertMemberRequest.getName())
        .password(passwordEncoder.encode(insertMemberRequest.getPassword()))
        .role(DEFAULT_ROLE)
        .build();

    return MemberDto.Response.from(memberRepository.save(memberEntity));
  }

  /**
   * 회원 수정
   *
   * @param id                  수정할 회원 아이디
   * @param updateMemberRequest 수정할 회원 정보
   * @return 수정된 회원 정보
   */
  @Transactional
  public MemberDto.Response updateMember(Long id, MemberDto.UpdateRequest updateMemberRequest) {

    Member memberEntity = getMemberEntity(id);

    if (StringUtils.hasText(updateMemberRequest.getName())) {
      memberEntity.setName(updateMemberRequest.getName());
    }

    if (StringUtils.hasText(updateMemberRequest.getEmail())) {
      memberEntity.setEmail(updateMemberRequest.getEmail());
    }

    return MemberDto.Response.from(memberRepository.save(memberEntity));
  }

  /**
   * 회원 삭제
   *
   * @param id 삭제할 회원의 아이디
   * @return 삭제된 회원 정보
   */
  @Transactional
  public MemberDto.Response deleteMember(Long id) {
    Member memberEntity = getMemberEntity(id);
    memberRepository.delete(memberEntity);
    return MemberDto.Response.from(memberEntity);
  }

  /**
   * 회원 엔티티 조회
   *
   * @param memberId 회원 아이디
   * @return 회원 엔티티
   */
  private Member getMemberEntity(Long memberId) {
    return memberRepository.findById(memberId)
        .orElseThrow(() -> new ApiException(ApiStatus.MEMBER_NOT_FOUND));
  }
}

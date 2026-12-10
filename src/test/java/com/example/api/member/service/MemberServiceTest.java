package com.example.api.member.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Member;
import com.example.api.domain.repository.MemberRepository;
import com.example.api.member.dto.MemberDto;
import com.example.api.support.IntegrationTestSupport;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class MemberServiceTest extends IntegrationTestSupport {

  private static final String MEMBER_EMAIL_PREFIX = "tester";
  private static final String MEMBER_NAME_PREFIX = "테스터";
  private static final String MEMBER_PASSWORD = "password1!";

  private static final String UPDATED_MEMBER_EMAIL = "tester2@example.com";
  private static final String UPDATED_MEMBER_NAME = "테스터2";

  @Autowired
  private MemberService memberService;

  @Autowired
  private MemberRepository memberRepository;

  @Autowired
  private EntityManager entityManager;

  @Autowired
  private ObjectMapper objectMapper;

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getMemberList - 회원 목록 조회")
  @Nested
  class TestGetMemberList {

    @BeforeEach
    void setUp() {
      setUpMemberList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("회원 목록 조회 성공")
    @Transactional
    @Test
    void getMemberList_success() {

      // Given
      String memberEmail = MEMBER_EMAIL_PREFIX + "_1";
      String memberName = MEMBER_NAME_PREFIX + "_1";
      MemberDto.Request memberRequest = MemberDto.Request.of(memberEmail, memberName);

      // When
      List<MemberDto.Response> memberList = memberService.getMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isFalse();
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getPagedMemberList - 페이징이 적용된 회원 목록 조회")
  @Nested
  class TestGetPagedTodoList {

    @BeforeEach
    void setUp() {
      setUpMemberList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("페이징이 적용된 할 일 목록 조회")
    @Transactional
    @Test
    void getPagedMemberList_success() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 1, 3, null);

      // When
      Page<MemberDto.Response> pageResult = memberService.getPagedMemberList(pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue()
      );
    }

    @Order(2)
    @DisplayName("페이징 및 정렬 조건이 포함된 회원 목록 조회")
    @Transactional
    @Test
    void getPagedMemberList_withSorting() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 1, 3,
          //List.of("email,desc", "name,desc"));
          List.of("email,desc"));
      //MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 1, 3, null);

      // When
      Page<MemberDto.Response> pageResult = memberService.getPagedMemberList(pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue(),
          () -> assertThat(pageResult.getContent().get(0).getEmail())
              .isGreaterThanOrEqualTo(pageResult.getContent().get(1).getEmail())
      );
    }

    @Order(3)
    @DisplayName("잘못된 정렬 필드 요청 시 예외 발생")
    @Transactional
    @Test
    void getPagedMemberList_withInvalidSortField() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 1, 3,
          List.of("invalidField,desc"));

      // When
      ApiException apiException = assertThrows(
          ApiException.class, () -> memberService.getPagedMemberList(pageRequest));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode())
              .isEqualTo(ApiStatus.VALIDATION_METHOD_ARGUMENT_INVALID.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.VALIDATION_METHOD_ARGUMENT_INVALID.getMessage())
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getMember - 특정 회원 조회")
  @Nested
  class TestGetMember {

    @Order(1)
    @DisplayName("특정 회원 조회 성공")
    @Transactional
    @Test
    void getMember_success() {

      // Given
      String uniqueId = UUID.randomUUID().toString().substring(0, 8);
      String memberEmail = MEMBER_EMAIL_PREFIX + uniqueId;
      String memberName = MEMBER_NAME_PREFIX + uniqueId;
      Long memberId = saveMemberAndReturnId(memberEmail, memberName, MEMBER_PASSWORD);
      clearPersistenceContext();

      // When
      MemberDto.Response memberResponse = memberService.getMember(memberId);

      // Then
      assertAll(
          () -> assertThat(memberResponse.getName()).isEqualTo(memberName),
          () -> assertThat(memberResponse.getEmail()).isEqualTo(memberEmail)
      );
    }

    @Order(2)
    @DisplayName("존재하지 않은 회원 아이디로 조회 실패")
    @Transactional
    @Test
    void getMember_notFoundId() {

      // Given
      Long notFoundId = 0L;

      // When
      ApiException apiException = assertThrows(
          ApiException.class, () -> memberService.getMember(notFoundId));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode()).isEqualTo(ApiStatus.MEMBER_NOT_FOUND.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.MEMBER_NOT_FOUND.getMessage())
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("insertMember - 회원 추가")
  @Nested
  class TestInsertMember {

    @Order(1)
    @DisplayName("회원 추가 성공")
    @Transactional
    @Test
    void insertMember_success() {

      // Given
      String uniqueId = UUID.randomUUID().toString().substring(0, 8);
      String memberEmail = MEMBER_EMAIL_PREFIX + uniqueId;
      String memberName = MEMBER_NAME_PREFIX + uniqueId;
      MemberDto.InsertRequest insertRequest = MemberDto.InsertRequest.of(
          memberEmail, memberName, MEMBER_PASSWORD);

      // When
      MemberDto.Response memberResponse = memberService.insertMember(insertRequest);
      clearPersistenceContext();

      // Then
      MemberDto.Response savedResponse = memberService.getMember(memberResponse.getId());
      assertAll(
          () -> assertThat(savedResponse.getEmail()).isEqualTo(insertRequest.getEmail()),
          () -> assertThat(savedResponse.getName()).isEqualTo(insertRequest.getName())
      );
    }

    @Order(2)
    @DisplayName("이메일 중복으로 회원 추가 실패")
    @Transactional
    @Test
    void insertMember_emailDuplicate() {

      // Given
      String uniqueId = UUID.randomUUID().toString().substring(0, 8);
      String memberEmail = MEMBER_EMAIL_PREFIX + uniqueId;
      String memberName = MEMBER_NAME_PREFIX + uniqueId;
      saveMemberAndReturnId(memberEmail, memberName, MEMBER_PASSWORD);

      MemberDto.InsertRequest duplicateRequest = MemberDto.InsertRequest.of(
          memberEmail, memberName, MEMBER_PASSWORD);

      // When
      ApiException apiException = assertThrows(ApiException.class, () ->
          memberService.insertMember(duplicateRequest));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode())
              .isEqualTo(ApiStatus.MEMBER_EMAIL_DUPLICATED.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.MEMBER_EMAIL_DUPLICATED.getMessage())
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("updateMember - 회원 정보 수정")
  @Nested
  class TestUpdateMember {

    @Order(1)
    @DisplayName("회원 정보 수정 성공")
    @Transactional
    @Test
    void updateMember_success() {

      // Given
      String uniqueId = UUID.randomUUID().toString().substring(0, 8);
      String memberEmail = MEMBER_EMAIL_PREFIX + uniqueId;
      String memberName = MEMBER_NAME_PREFIX + uniqueId;
      Long memberId = saveMemberAndReturnId(memberEmail, memberName, MEMBER_PASSWORD);
      clearPersistenceContext();

      MemberDto.UpdateRequest updateRequest = MemberDto.UpdateRequest.of(
          UPDATED_MEMBER_EMAIL, UPDATED_MEMBER_NAME);

      // When
      MemberDto.Response updatedResponse = memberService.updateMember(memberId, updateRequest);
      clearPersistenceContext();

      // Then
      assertAll(
          () -> assertThat(updatedResponse.getName()).isEqualTo(updateRequest.getName()),
          () -> assertThat(updatedResponse.getEmail()).isEqualTo(updateRequest.getEmail())
      );
    }

    @Order(2)
    @DisplayName("존재하지 않는 회원 아이디로 수정 시 실패")
    @Transactional
    @Test
    void updateMember_notFound() {

      // Given
      MemberDto.UpdateRequest updateRequest = MemberDto.UpdateRequest.of(
          MEMBER_EMAIL_PREFIX + "수정", MEMBER_NAME_PREFIX + "수정");

      // When
      ApiException exception = assertThrows(ApiException.class, () ->
          memberService.updateMember(0L, updateRequest));

      // Then
      assertThat(exception.getApiStatus().getCode()).isEqualTo(ApiStatus.MEMBER_NOT_FOUND.getCode());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("deleteMember - 회원 삭제")
  @Nested
  class TestDeleteMember {

    @Order(1)
    @DisplayName("회원 삭제 성공")
    @Transactional
    @Test
    void deleteMember_success() {

      // Given
      Long memberId = saveMemberAndReturnId(MEMBER_EMAIL_PREFIX, MEMBER_NAME_PREFIX,
          MEMBER_PASSWORD);
      clearPersistenceContext();

      // When
      memberService.deleteMember(memberId);

      // Then
      assertThat(memberRepository.findById(memberId).isEmpty()).isTrue();
    }

    @Order(2)
    @DisplayName("존재하지 않은 회원 아이디로 삭제 시 실패")
    @Transactional
    @Test
    void deleteMember_notFound() {

      // Given
      Long notFoundId = 0L;

      // When
      ApiException exception = assertThrows(ApiException.class, () ->
          memberService.deleteMember(notFoundId));

      // Then
      assertThat(exception.getApiStatus().getCode()).isEqualTo(ApiStatus.MEMBER_NOT_FOUND.getCode());
    }
  }

  @Disabled
  private void clearPersistenceContext() {
    entityManager.flush();
    entityManager.clear();
  }

  @Disabled
  private void setUpMemberList() {
    for (int i = 1; i <= 5; i++) {
      String memberEmail = MEMBER_EMAIL_PREFIX + "_" + i + "@example.com";
      String memberName = MEMBER_NAME_PREFIX + "_" + i;
      memberRepository.save(
          Member.builder()
              .email(memberEmail)
              .name(memberName)
              .password(MEMBER_PASSWORD)
              .build());
    }
  }

  @Disabled
  private Long saveMemberAndReturnId(String email, String name, String password) {
    return memberRepository.save(
        Member.builder()
            .email(email)
            .name(name)
            .password(password)
            .build()).getId();
  }
}

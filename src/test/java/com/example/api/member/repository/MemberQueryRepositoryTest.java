package com.example.api.member.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Member;
import com.example.api.domain.repository.MemberRepository;
import com.example.api.domain.repository.TodoRepository;
import com.example.api.member.dto.MemberDto;
import com.example.api.support.IntegrationTestSupport;
import jakarta.persistence.EntityManager;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Assertions;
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
import org.springframework.test.annotation.Rollback;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class MemberQueryRepositoryTest extends IntegrationTestSupport {

  private static final String MEMBER_EMAIL_PREFIX = "tester";
  private static final String MEMBER_NAME_PREFIX = "테스트";
  private static final String NON_EXISTENT_MEMBER_NAME = "존재하지않는이름";
  private static final String NON_EXISTENT_MEMBER_EMAIL = "nonexistent@example.com";

  private static final String TODO_TITLE_PREFIX = "할 일 제목";
  private static final String TODO_DESCRIPTION_PREFIX = "할 일 내용";

  @Autowired
  private MemberQueryRepository memberQueryRepository;

  @Autowired
  private MemberRepository memberRepository;

  @Autowired
  private TodoRepository todoRepository;

  @Autowired
  private EntityManager entityManager;

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("selectMemberList - 회원 목록 조회")
  @Nested
  class TestSelectMemberList {

    @BeforeEach
    void setUp() {
      setUpMemberAndTodoList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("검색 조건 없이 회원 목록 조회")
    @Transactional
    @Test
    void selectMemberList() {

      // Given
      MemberDto.Request memberRequest = MemberDto.Request.builder().build();

      // When
      List<MemberDto.Response> memberList = memberQueryRepository.selectMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isFalse();
    }

    @Order(2)
    @DisplayName("이름 조건으로 회원 목록 조회")
    @Transactional
    @Test
    void selectMemberList_byName() {

      // Given
      String memberName = MEMBER_NAME_PREFIX + "_1";
      MemberDto.Request memberRequest = MemberDto.Request.of(null, memberName);

      // When
      List<MemberDto.Response> memberList = memberQueryRepository.selectMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isFalse();
    }

    @Order(3)
    @DisplayName("이메일 조건으로 회원 목록 조회")
    @Transactional
    @Test
    void selectMemberList_byEmail() {

      // Given
      String memberEmail = MEMBER_EMAIL_PREFIX + "_1";
      MemberDto.Request memberRequest = MemberDto.Request.of(memberEmail, null);

      // When
      List<MemberDto.Response> memberList = memberQueryRepository.selectMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isFalse();
    }

    @Order(4)
    @DisplayName("이름과 이메일 조건으로 회원 목록 조회")
    @Transactional
    @Test
    void selectMemberList_byNameAndEmail() {

      // Given
      String memberEmail = MEMBER_EMAIL_PREFIX + "_1";
      String memberName = MEMBER_NAME_PREFIX + "_1";
      MemberDto.Request memberRequest = MemberDto.Request.of(memberEmail, memberName);

      // When
      List<MemberDto.Response> memberList = memberQueryRepository.selectMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isFalse();
    }

    @Order(5)
    @DisplayName("존재하지 않는 이름으로 회원 목록 조회 시 빈 리스트 반환")
    @Transactional
    @Test
    void selectMemberList_withNonExistentName() {

      // Given
      MemberDto.Request memberRequest = MemberDto.Request.of(null, NON_EXISTENT_MEMBER_NAME);

      // When
      List<MemberDto.Response> memberList = memberQueryRepository.selectMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isTrue();
    }

    @Order(6)
    @DisplayName("존재하지 않는 이메일로 회원 목록 조회 시 빈 리스트 반환")
    @Transactional
    @Test
    void selectMemberList_withNonExistentEmail() {

      // Given
      MemberDto.Request memberRequest = MemberDto.Request.of(NON_EXISTENT_MEMBER_EMAIL, null);

      // When
      List<MemberDto.Response> memberList = memberQueryRepository.selectMemberList(memberRequest);

      // Then
      assertThat(memberList.isEmpty()).isTrue();
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("selectPagedMemberList - 페이징이 적용된 회원 목록 조회")
  @Nested
  class TestSelectPagedMemberList {

    @BeforeEach
    void setUp() {
      setUpMemberAndTodoList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("페이징이 적용된 회원 목록 조회")
    @Transactional
    @Rollback()
    @Test
    void selectPagedMemberList() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 0, 3, null);

      // When
      Page<MemberDto.Response> pageResult = memberQueryRepository.selectPagedMemberList(
          pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue()
      );
    }

    @Order(2)
    @DisplayName("페이징 및 정렬 조건이 적용된 회원 목록 조회")
    @Transactional
    @Test
    void selectPagedMemberList_withSorting() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 1, 3,
          List.of("name,desc", "email,asc"));

      // When
      Page<MemberDto.Response> pageResult = memberQueryRepository.selectPagedMemberList(
          pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue()
      );
    }

    @Order(3)
    @DisplayName("이름, 이메일 조건과 페이징 및 정렬이 적용된 포함된 회원 목록 조회")
    @Transactional
    @Test
    void selectPagedMemberList_byNameAndEmailWithSorting() {

      // Given
      String memberEmail = MEMBER_EMAIL_PREFIX + "_1";
      String memberName = MEMBER_NAME_PREFIX + "_1";
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest
          .of(memberEmail, memberName, 1, 3, null);

      // When
      Page<MemberDto.Response> pageResult = memberQueryRepository.selectPagedMemberList(
          pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(1),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue()
      );
    }

    @Order(4)
    @DisplayName("존재하지 않는 페이지 요청 시 빈 페이지 반환")
    @Transactional
    @Test
    void selectPagedMemberList_withOutOfRangePage() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 999, 3, null);

      // When
      Page<MemberDto.Response> pageResult = memberQueryRepository.selectPagedMemberList(
          pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().isEmpty()).isTrue(),
          () -> assertThat(pageResult.getNumber() + 1).isEqualTo(999)
      );
    }

    @Order(5)
    @DisplayName("잘못된 정렬 필드 요청 시 예외 발생")
    @Transactional
    @Test
    void selectPagedMemberList_withInvalidSortField() {

      // Given
      MemberDto.PageRequest pageRequest = MemberDto.PageRequest.of(null, null, 1, 3,
          List.of("invalidField,desc"));

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> memberQueryRepository.selectPagedMemberList(pageRequest));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode())
              .isEqualTo(ApiStatus.VALIDATION_METHOD_ARGUMENT_INVALID.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.VALIDATION_METHOD_ARGUMENT_INVALID.getMessage())
      );
    }
  }

  @Disabled
  private void clearPersistenceContext() {
    entityManager.flush();
    entityManager.clear();
  }

  @Disabled
  private void setUpMemberAndTodoList() {
    for (int i = 1; i < 10; i++) {
      String memberEmail = MEMBER_EMAIL_PREFIX + "_" + i + "@example.com";
      String memberName = MEMBER_NAME_PREFIX + "_" + i;
      memberRepository.save(Member.builder()
          .email(memberEmail)
          .name(memberName)
          .build());
    }
  }
}

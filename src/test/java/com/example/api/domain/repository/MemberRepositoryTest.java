package com.example.api.domain.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.example.api.domain.entity.Member;
import com.example.api.domain.entity.Todo;
import com.example.api.support.IntegrationTestSupport;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class MemberRepositoryTest extends IntegrationTestSupport {

  private static final String TEST_NAME = "test01";
  private static final String TEST_EMAIL = "test01@gmail.com";

  @Autowired
  MemberRepository memberRepository;

  @Autowired
  TodoRepository todoRepository;

  @Autowired
  EntityManager entityManager;

  @Order(1)
  @DisplayName("모든 회원 조회 시, 모든 회원 반환")
  @Transactional
  @Test
  void findAllMembers() {

    // Given
    setUpMemberList();
    clearPersistenceContext();

    // When
    List<Member> memberList = memberRepository.findAll();

    // Then
    log.debug("memberList : {}", memberList);
    assertThat(memberList.isEmpty()).isFalse();
  }

  @Order(2)
  @DisplayName("회원 ID로 조회 시, 해당 회원 반환")
  @Transactional
  @Test
  void findMember_byId() {

    // Given
    Long memberId = saveMemberAndReturnId(TEST_NAME, TEST_EMAIL);
    clearPersistenceContext();
    log.debug("memberId : {}", memberId);

    // When
    Optional<Member> optMember = memberRepository.findById(memberId);

    // Then
    assertThat(optMember.isPresent()).isTrue();
    Member memberEntity = optMember.get();
    assertThat(memberEntity.getName()).isEqualTo(TEST_NAME);
    assertThat(memberEntity.getEmail()).isEqualTo(TEST_EMAIL);
  }

  @Order(3)
  @DisplayName("회원 저장 요청 시, 저장된 회원 반환")
  @Transactional
  @Test
  void saveNewMember() throws Exception {

    // Given
    Member requestMember = Member.builder()
        .name("test01")
        .email("test01@gmail.com")
        .build();

    // When
    memberRepository.save(requestMember);
    clearPersistenceContext();

    // Then
    Optional<Member> opMember = memberRepository.findById(requestMember.getId());
    if (opMember.isPresent()) {
      Member insertMember = opMember.get();
      assertThat(insertMember.getName()).isEqualTo(requestMember.getName());
      assertThat(insertMember.getEmail()).isEqualTo(requestMember.getEmail());
    } else {
      log.debug("requestMember : {}, opMember : {}", requestMember, opMember);
      throw new IllegalStateException("저장한 회원을 찾을 수 없습니다.");
    }
  }

  @Order(4)
  @DisplayName("회원 수정 요청 시, 수정된 회원 반환")
  @Transactional
  @Test
  void updateExistingMember() throws Exception {

    // Given
    Long memberId = saveMemberAndReturnId(TEST_NAME, TEST_EMAIL);
    clearPersistenceContext();

    Member requestMember = Member.builder()
        .id(memberId)
        .name("test02")
        .email("test02@gmail.com")
        .build();

    // When
    Member updatedMember = memberRepository.save(requestMember);
    clearPersistenceContext();

    // Then
    Member savedMember = memberRepository.findById(updatedMember.getId())
        .orElseThrow(() -> new Exception("회원 수정 실패"));

    assertAll(
        () -> assertThat(savedMember.getName()).isEqualTo(requestMember.getName()),
        () -> assertThat(savedMember.getEmail()).isEqualTo(requestMember.getEmail())
    );
  }

  @Order(5)
  @DisplayName("회원 삭제 요청 시, 해당 회원 제거")
  @Transactional
  @Test
  void deleteMember_byId() {

    // Given
    Long memberId = saveMemberAndReturnId(TEST_NAME, TEST_EMAIL);
    clearPersistenceContext();

    // When
    memberRepository.deleteById(memberId);

    // Then
    assertThat(memberRepository.findById(memberId).isEmpty()).isTrue();
  }

  @Disabled
  private void clearPersistenceContext() {
    entityManager.flush();
    entityManager.clear();
  }

  @Disabled
  private Member saveMemberAndEntity(String name, String email) {
    return memberRepository.save(
        Member.builder()
            .name(name)
            .email(email)
            .build());
  }

  @Disabled
  private Long saveMemberAndReturnId(String name, String email) {
    return saveMemberAndEntity(name, email).getId();
  }

  @Disabled
  private void setUpMemberList() {
    for (int i = 1; i <= 5; i++) {
      String name = "test" + i;
      String email = "test" + i + "@example.com";
      Member memberEntity = memberRepository.save(saveMemberAndEntity(name, email));
      for (int j = 1; j <= 3; j++) {
        todoRepository.save(createTodoEntity(memberEntity.getId(), j));
      }
    }
  }

  @Disabled
  private Todo createTodoEntity(Long memberId, int index) {
    String title = "할 일 " + index;
    String description = "할 일 설명 " + index;
    boolean completed = index % 2 == 0;
    return Todo.builder()
        .memberId(memberId)
        .title(title)
        .description(description)
        .completed(completed)
        .build();
  }
}

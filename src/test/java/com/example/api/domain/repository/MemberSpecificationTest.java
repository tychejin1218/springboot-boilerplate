package com.example.api.domain.repository;


import static org.assertj.core.api.Assertions.assertThat;

import com.example.api.domain.entity.Member;
import com.example.api.domain.entity.Todo;
import com.example.api.support.IntegrationTestSupport;
import jakarta.persistence.EntityManager;
import java.util.List;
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
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class MemberSpecificationTest extends IntegrationTestSupport {

  private static final String TEST_NAME_PREFIX = "test";

  @Autowired
  MemberRepository memberRepository;

  @Autowired
  TodoRepository todoRepository;

  @Autowired
  EntityManager entityManager;

  @Order(1)
  @DisplayName("Specification(likeName)을 사용하여 회원 목록을 조회")
  @Transactional
  @Test
  void findMembers_byNameUsingSpecification() {

    // Given
    setUpMemberList();
    clearPersistenceContext();

    // When
    List<Member> memberList = memberRepository.findAll(
        MemberSpecification.likeName(TEST_NAME_PREFIX) // 상수 사용
    );

    // Then
    log.debug("memberList : {}", memberList);
    assertThat(memberList.isEmpty()).isFalse();
  }

  @Order(2)
  @DisplayName("Specification(likeEmail)을 사용하여 회원 목록을 조회")
  @Transactional
  @Test
  void findMembers_byEmailUsingSpecification() {

    // Given
    setUpMemberList();
    clearPersistenceContext();

    // When
    List<Member> memberList = memberRepository.findAll(
        MemberSpecification.likeEmail("example")
    );

    // Then
    log.debug("memberList : {}", memberList);
    assertThat(memberList.isEmpty()).isFalse();
  }

  @Order(3)
  @DisplayName("Specification(likeName)을 사용할 때 정렬 조건(Sort)를 추가하여 회원 목록을 조회")
  @Transactional
  @Test
  void findMembers_byNameWithSortingUsingSpecification() {

    // Given
    setUpMemberList();
    clearPersistenceContext();

    Sort sort = Sort.by(Sort.Order.desc("id"));

    // When
    List<Member> memberList = memberRepository.findAll(
        MemberSpecification.likeName(TEST_NAME_PREFIX), // 상수 사용
        sort
    );

    // Then
    log.debug("memberList : {}", memberList);
    assertThat(memberList.isEmpty()).isFalse();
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
  private void setUpMemberList() {
    for (int i = 1; i <= 5; i++) {
      String name = TEST_NAME_PREFIX + i; // 상수 사용
      String email = TEST_NAME_PREFIX + i + "@example.com"; // 상수 사용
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

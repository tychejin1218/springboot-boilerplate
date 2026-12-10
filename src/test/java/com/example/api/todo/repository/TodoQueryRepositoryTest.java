package com.example.api.todo.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Todo;
import com.example.api.support.IntegrationTestSupport;
import com.example.api.todo.dto.TodoDto;
import com.example.api.todo.dto.TodoDto.Response;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class TodoQueryRepositoryTest extends IntegrationTestSupport {

  private static final String TODO_TITLE_PREFIX = "할 일 제목";
  private static final String TODO_DESCRIPTION_PREFIX = "할 일 내용";

  @Autowired
  private TodoQueryRepository todoQueryRepository;

  @Autowired
  private EntityManager entityManager;

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("selectTodoList - 할 일 목록 조회")
  @Nested
  class TestSelectTodoList {

    @BeforeEach
    void setUp() {
      setUpTodoList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("검색 조건 없이 할 일 목록 조회")
    @Transactional
    @Test
    void selectTodoList() {

      // Given
      TodoDto.Request request = TodoDto.Request.builder().build();

      // When
      List<TodoDto.Response> todoList = todoQueryRepository.selectTodoList(request);

      // Then
      assertThat(todoList.isEmpty()).isFalse();
    }

    @Order(2)
    @DisplayName("제목 조건으로 조회")
    @Transactional
    @Test
    void selectTodoList_byTitle() {

      // Given
      String todoTitle = TODO_TITLE_PREFIX + "_1";
      TodoDto.Request todoRequest = TodoDto.Request.of(todoTitle,  null);

      // When
      List<TodoDto.Response> todoList = todoQueryRepository.selectTodoList(todoRequest);

      // Then
      assertThat(todoList.isEmpty()).isFalse();
    }

    @Order(4)
    @DisplayName("완료 여부 조건으로 조회")
    @Transactional
    @Test
    void selectTodoList_byCompleted() {

      // Given
      TodoDto.Request todoRequest = TodoDto.Request.of(null, null, true);

      // When
      List<TodoDto.Response> todoList = todoQueryRepository.selectTodoList(todoRequest);

      // Then
      assertThat(todoList.isEmpty()).isFalse();
    }

    @Order(5)
    @DisplayName("제목, 설명, 완료 여부로 조회")
    @Transactional
    @Test
    void selectTodoList_byTitleAndDescriptionAndCompleted() {

      // Given
      String todoTitle = TODO_TITLE_PREFIX + "_1";
      TodoDto.Request todoRequest = TodoDto.Request.of(todoTitle,  false);

      // When
      List<TodoDto.Response> todoList = todoQueryRepository.selectTodoList(todoRequest);

      // Then
      assertThat(todoList.isEmpty()).isFalse();
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("selectPagedTodoList - 페이징이 적용된 할 일 목록 조회")
  @Nested
  class TestSelectPagedTodoList {

    @BeforeEach
    void setUp() {
      setUpTodoList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("페이징이 적용된 할 일 목록 조회")
    @Transactional
    @Test
    void selectPagedTodoList() {

      // Given
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, null, 1, 3, null);

      // When
      Page<Response> pageResult = todoQueryRepository.selectPagedTodoList(pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue()
      );
    }

    @Order(2)
    @DisplayName("페이징 및 정렬 조건이 적용된 할 일 목록 조회")
    @Transactional
    @Test
    void selectPagedTodoList_withSorting() {

      // Given
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, null, 1, 3,
          List.of("title,desc", "id,asc"));

      // When
      Page<TodoDto.Response> pageResult = todoQueryRepository.selectPagedTodoList(pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue(),
          () -> assertThat(pageResult.getContent().get(0).getTitle())
              .isGreaterThanOrEqualTo(pageResult.getContent().get(1).getTitle())
      );
    }

    @Order(3)
    @DisplayName("잘못된 정렬 필드 요청 시 예외 발생")
    @Transactional
    @Test
    void selectPagedTodoList_withInvalidSortField() {

      // Given
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, null, 1, 3,
          List.of("invalidField,desc"));

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> todoQueryRepository.selectPagedTodoList(pageRequest));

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
  private void setUpTodoList() {
    for (int i = 1; i < 10; i++) {
      String title = TODO_TITLE_PREFIX + "_" + i;
      String description = TODO_DESCRIPTION_PREFIX + "_" + i;
      boolean completed = i % 2 == 0;
      entityManager.persist(
          Todo.builder()
              .title(title)
              .description(description)
              .completed(completed)
              .build()
      );
    }
  }
}

package com.example.api.todo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Todo;
import com.example.api.domain.repository.TodoRepository;
import com.example.api.support.IntegrationTestSupport;
import com.example.api.todo.dto.TodoDto;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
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
import tools.jackson.databind.ObjectMapper;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Slf4j
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class TodoServiceTest extends IntegrationTestSupport {

  private static final long MEMBER_ID = 3L;
  private static final long OTHER_MEMBER_ID = 1L;
  private static final String TODO_TITLE_PREFIX = "할 일 제목";
  private static final String TODO_DESCRIPTION_PREFIX = "할 일 내용";

  @Autowired
  TodoService todoService;

  @Autowired
  TodoRepository todoRepository;

  @Autowired
  EntityManager entityManager;

  @Autowired
  ObjectMapper objectMapper;


  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getTodoList - 할 일 목록 조회")
  @Nested
  class TestGetTodoList {

    @BeforeEach
    void setUp() {
      setUpTodoList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("할 일 목록 조회")
    @Transactional
    @Test
    void getTodoList() {

      // Given
      String todoTitle = TODO_TITLE_PREFIX + "_1";
      TodoDto.Request todoRequest = TodoDto.Request.of(todoTitle,  true);

      // When
      List<TodoDto.Response> todoList = todoService.getTodoList(todoRequest);

      // Then
      assertThat(todoList.isEmpty()).isFalse();
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getPagedTodoList - 페이징이 적용된 할 일 목록 조회")
  @Nested
  class TestGetPagedTodoList {

    @BeforeEach
    void setUp() {
      setUpTodoList();
      clearPersistenceContext();
    }

    @Order(1)
    @DisplayName("페이징이 적용된 할 일 목록 조회")
    @Transactional
    @Test
    void getPagedTodoList_success() {

      // Given
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, null, 1, 3);

      // When
      Page<TodoDto.Response> pageResult = todoService.getPagedTodoList(pageRequest);

      // Then
      assertAll(
          () -> assertThat(pageResult.getContent().size()).isEqualTo(3),
          () -> assertThat(pageResult.getTotalElements() > 0).isTrue(),
          () -> assertThat(pageResult.getTotalPages() > 0).isTrue()
      );
    }

    @Order(2)
    @DisplayName("페이징 및 정렬 조건이 포함된 할 일 목록 조회")
    @Transactional
    @Test
    void getPagedTodoList_withSorting() {

      // Given
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, true, 1, 3,
          List.of("title,desc", "id,asc"));

      // When
      Page<TodoDto.Response> pageResult = todoService.getPagedTodoList(pageRequest);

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
    void getPagedTodoList_withInvalidSortField() {

      // Given
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, null, 1, 3,
          List.of("invalidField,desc"));

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> todoService.getPagedTodoList(pageRequest));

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
  @DisplayName("getTodo - 특정 할 일 조회")
  @Nested
  class TestGetTodo {

    @Order(1)
    @DisplayName("특정 할 일 조회 성공")
    @Transactional
    @Test
    void getTodo_success() {

      // Given
      String uniqueId = UUID.randomUUID().toString().substring(0, 8);
      String todoTitle = TODO_TITLE_PREFIX + uniqueId;
      String todoDescription = TODO_DESCRIPTION_PREFIX + uniqueId;
      long todoId = saveTodoAndReturnId(todoTitle, todoDescription);
      clearPersistenceContext();

      // When
      TodoDto.Response todoResponse = todoService.getTodo(MEMBER_ID, todoId);

      // Then
      assertAll(
          () -> assertThat(todoResponse.getTitle()).isEqualTo(todoTitle),
          () -> assertThat(todoResponse.getDescription()).isEqualTo(todoDescription)
      );
    }

    @Order(2)
    @DisplayName("존재하지 않는 할 일 아이디로 조회 실패")
    @Transactional
    @Test
    void getTodo_notFoundId() {

      // Given
      Long notFoundId = 0L;

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> todoService.getTodo(MEMBER_ID, notFoundId));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode()).isEqualTo(ApiStatus.TODO_NOT_FOUND.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.TODO_NOT_FOUND.getMessage())
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("insertTodo - 할 일 추가")
  @Nested
  class TestInsertTodo {

    @Order(1)
    @DisplayName("할 일 추가 성공")
    @Transactional
    @Test
    void insertTodo_success() {

      // Given
      TodoDto.InsertRequest insertTodoRequest = TodoDto.InsertRequest.of(
          MEMBER_ID, TODO_TITLE_PREFIX, TODO_DESCRIPTION_PREFIX);

      // When
      TodoDto.Response todoResponse = todoService.insertTodo(insertTodoRequest);
      clearPersistenceContext();

      // Then
      TodoDto.Response savedTodoResponse = todoService.getTodo(MEMBER_ID, todoResponse.getId());
      assertAll(
          () -> assertThat(savedTodoResponse.getTitle()).isEqualTo(insertTodoRequest.getTitle()),
          () -> assertThat(savedTodoResponse.getDescription()).isEqualTo(insertTodoRequest.getDescription())
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("updateTodo - 할 일 수정")
  @Nested
  class TestUpdateTodo {

    @Order(1)
    @DisplayName("할 일 수정 성공")
    @Transactional
    @Test
    void updateTodo_success() throws Exception {

      // Given
      TodoDto.Response existingTodoResponse = saveTodoAndReturnResponse(TODO_TITLE_PREFIX,
          TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      TodoDto.UpdateRequest updateTodoRequest = TodoDto.UpdateRequest.of(
          "수정된 할 일 제목", "수정된 할 일 내용", true);

      // When
      TodoDto.Response updatedTodoResponse = todoService.updateTodo(
          MEMBER_ID, existingTodoResponse.getId(), updateTodoRequest);
      clearPersistenceContext();

      // Then
      Todo savedTodo = todoRepository.findById(updatedTodoResponse.getId())
          .orElseThrow(() -> new Exception("Todo 수정 실패"));
      assertAll(
          () -> assertThat(savedTodo.getTitle()).isEqualTo(updateTodoRequest.getTitle()),
          () -> assertThat(savedTodo.getDescription()).isEqualTo(updateTodoRequest.getDescription()),
          () -> assertThat(savedTodo.getCompleted()).isTrue()
      );
    }

    @Order(2)
    @DisplayName("존재하지 않는 할 일 아이디로 수정 시 실패")
    @Transactional
    @Test
    void updateTodo_notFoundId() {

      // Given
      TodoDto.UpdateRequest updateTodoRequest = TodoDto.UpdateRequest.builder()
          .title("수정된 할 일")
          .description("수정된 할 일 설명")
          .completed(true)
          .build();

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> todoService.updateTodo(MEMBER_ID, 0L, updateTodoRequest));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode()).isEqualTo(ApiStatus.TODO_NOT_FOUND.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.TODO_NOT_FOUND.getMessage())
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("updateTodoCompleted - 할 일 완료 상태 변경")
  @Nested
  class TestUpdateTodoCompleted {

    @Order(1)
    @DisplayName("할 일 완료 상태 변경 성공")
    @Transactional
    @Test
    void updateTodoCompleted_success() {

      // Given
      TodoDto.Response existingTodoResponse = saveTodoAndReturnResponse(TODO_TITLE_PREFIX,
          TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      TodoDto.DynamicRequest dynamicRequest = TodoDto.DynamicRequest.of(
          existingTodoResponse.getId(), true);

      // When
      todoService.updateTodoCompleted(dynamicRequest);
      clearPersistenceContext();

      // Then
      Todo updatedTodo = todoRepository.findById(dynamicRequest.getId())
          .orElseThrow(() -> new RuntimeException("Todo 수정 실패"));
      assertThat(updatedTodo.getCompleted()).isTrue();
    }

    @Order(2)
    @DisplayName("존재하지 않는 할 일 ID로 완료 상태 변경 시 실패")
    @Transactional
    @Test
    void updateTodoCompleted_notFoundId() {

      // Given
      TodoDto.DynamicRequest dynamicRequest = TodoDto.DynamicRequest.of(0L, true);

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> todoService.updateTodoCompleted(dynamicRequest)
      );

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode()).isEqualTo(ApiStatus.TODO_NOT_FOUND.getCode()),
          () -> assertThat(apiException.getApiStatus().getMessage())
              .isEqualTo(ApiStatus.TODO_NOT_FOUND.getMessage())
      );
    }
  }

  @DisplayName("소유자 검사 - 등록한 회원만 수정·삭제")
  @Nested
  class TestOwnership {

    @DisplayName("다른 회원이 수정하면 PERMISSION_FORBIDDEN 이고 내용이 바뀌지 않는다")
    @Transactional
    @Test
    void updateTodo_notOwner() {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE_PREFIX, TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      // When
      ApiException apiException = Assertions.assertThrows(ApiException.class,
          () -> todoService.updateTodo(OTHER_MEMBER_ID, todoId,
              TodoDto.UpdateRequest.of("남이 바꾼 제목", "남이 바꾼 내용", true)));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus()).isEqualTo(ApiStatus.PERMISSION_FORBIDDEN),
          () -> assertThat(todoRepository.findById(todoId).orElseThrow().getTitle())
              .isEqualTo(TODO_TITLE_PREFIX)
      );
    }

    @DisplayName("다른 회원이 단건 조회하면 PERMISSION_FORBIDDEN")
    @Transactional
    @Test
    void getTodo_notOwner() {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE_PREFIX, TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      // When
      ApiException apiException = Assertions.assertThrows(ApiException.class,
          () -> todoService.getTodo(OTHER_MEMBER_ID, todoId));

      // Then
      assertThat(apiException.getApiStatus()).isEqualTo(ApiStatus.PERMISSION_FORBIDDEN);
    }

    @DisplayName("목록 조회에 회원 아이디를 주면 그 회원의 할 일만 나온다")
    @Transactional
    @Test
    void getTodoList_onlyOwn() {

      // Given: MEMBER_ID 소유 1건
      Long todoId = saveTodoAndReturnId(TODO_TITLE_PREFIX, TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      // When
      List<TodoDto.Response> own = todoService.getTodoList(
          TodoDto.Request.builder().memberId(MEMBER_ID).build());
      List<TodoDto.Response> others = todoService.getTodoList(
          TodoDto.Request.builder().memberId(OTHER_MEMBER_ID).build());
      TodoDto.PageRequest pageRequest = TodoDto.PageRequest.of(null, null, null, 1, 100);
      pageRequest.setMemberId(OTHER_MEMBER_ID);

      // Then
      assertAll(
          () -> assertThat(own).extracting(TodoDto.Response::getId).contains(todoId),
          () -> assertThat(others).extracting(TodoDto.Response::getId).doesNotContain(todoId),
          () -> assertThat(todoService.getPagedTodoList(pageRequest).getContent())
              .extracting(TodoDto.Response::getId).doesNotContain(todoId)
      );
    }

    @DisplayName("다른 회원이 삭제하면 PERMISSION_FORBIDDEN 이고 지워지지 않는다")
    @Transactional
    @Test
    void deleteTodo_notOwner() {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE_PREFIX, TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      // When
      ApiException apiException = Assertions.assertThrows(ApiException.class,
          () -> todoService.deleteTodo(OTHER_MEMBER_ID, todoId));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus()).isEqualTo(ApiStatus.PERMISSION_FORBIDDEN),
          () -> assertThat(todoRepository.findById(todoId)).isPresent()
      );
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("deleteTodo - 할 일 삭제")
  @Nested
  class TestDeleteTodo {

    @Order(1)
    @DisplayName("할 일 삭제 성공")
    @Transactional
    @Test
    void deleteTodo_success() {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE_PREFIX, TODO_DESCRIPTION_PREFIX);
      clearPersistenceContext();

      // When
      todoService.deleteTodo(MEMBER_ID, todoId);

      // Then
      assertThat(todoRepository.findById(todoId).isEmpty()).isTrue();
    }

    @Order(2)
    @DisplayName("존재하지 않는 할 일 아이디 삭제 시 실패")
    @Transactional
    @Test
    void deleteTodo_notFoundId() {

      // Given
      Long notFoundId = 0L;

      // When
      ApiException apiException = Assertions.assertThrows(
          ApiException.class, () -> todoService.deleteTodo(MEMBER_ID, notFoundId));

      // Then
      assertAll(
          () -> assertThat(apiException.getApiStatus().getCode()).isEqualTo(ApiStatus.TODO_NOT_FOUND.getCode()),
          () -> assertThat(apiException.getApiStatus().getCode()).isEqualTo(ApiStatus.TODO_NOT_FOUND.getCode())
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
    for (int i = 1; i <= 10; i++) {
      String title = TODO_TITLE_PREFIX + "_" + i;
      String description = TODO_DESCRIPTION_PREFIX + "_" + i;
      boolean completed = i % 2 == 0;
      todoRepository.save(
          Todo.builder()
              .title(title)
              .description(description)
              .completed(completed)
              .build());
    }
  }

  @Disabled
  private Long saveTodoAndReturnId(String title, String description) {
    return todoRepository.save(
        Todo.builder()
            .memberId(MEMBER_ID)
            .title(title)
            .description(description)
            .completed(false)
            .build()).getId();
  }

  @Disabled
  private TodoDto.Response saveTodoAndReturnResponse(String title, String description) {
    Todo todoEntity = todoRepository.save(
        Todo.builder()
            .memberId(MEMBER_ID)
            .title(title)
            .description(description)
            .completed(false)
            .build());
    return TodoDto.Response.from(todoEntity, null);
  }
}

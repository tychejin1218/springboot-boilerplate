package com.example.api.todo.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.api.auth.dto.AuthDto;
import com.example.api.auth.service.AuthService;
import com.example.api.common.type.ApiStatus;
import com.example.api.support.IntegrationTestSupport;
import com.example.api.todo.dto.TodoDto;
import com.example.api.todo.service.TodoService;
import jakarta.persistence.EntityManager;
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
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class TodoControllerTest extends IntegrationTestSupport {

  private static final String TODOS_BASE_URL = "/todos";

  private static final String TODO_TITLE = "할 일 제목";
  private static final String TODO_DESCRIPTION = "할 일 내용";

  private static final String CONTAINS_TODO_TITLE = "제목";
  private static final String CONTAINS_TODO_DESCRIPTION = "내용";

  private static final String UPDATED_TODO_TITLE = TODO_TITLE + " 수정";
  private static final String UPDATED_TODO_DESCRIPTION = TODO_DESCRIPTION + " 수정";

  private static final long MEMBER_ID = 3L;
  private static final long OTHER_MEMBER_ID = 1L;
  private static final String MEMBER_PASSWORD = "password1!";
  private static final String MEMBER_EMAIL = "tester@example.com";

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String BEARER_TOKEN_PREFIX = "Bearer ";

  private static final String PATH_STATUS_CODE = "$.statusCode";
  private static final String PATH_MESSAGE = "$.message";

  @Autowired
  MockMvc mockMvc;

  @Autowired
  TodoService todoService;

  @Autowired
  AuthService authService;

  @Autowired
  EntityManager entityManager;

  @Autowired
  ObjectMapper objectMapper;

  private String token;

  @BeforeEach
  void setUp() {
    this.token = getToken();
  }

  private String getToken() {
    return authService.login(AuthDto.LoginRequest.builder()
        .email(MEMBER_EMAIL)
        .password(MEMBER_PASSWORD)
        .build()).getAccessToken();
  }

  @DisplayName("소유자 검사")
  @Nested
  class TestOwnership {

    @DisplayName("다른 회원의 할 일을 수정·삭제·조회하면 403 PERMISSION_FORBIDDEN")
    @Transactional
    @Test
    void updateAndDeleteTodo_notOwner_forbidden() throws Exception {

      // Given: 로그인 회원(MEMBER_ID)이 아닌 회원의 할 일
      Long todoId = todoService.insertTodo(
          TodoDto.InsertRequest.of(OTHER_MEMBER_ID, TODO_TITLE, TODO_DESCRIPTION)).getId();
      clearPersistenceContext();

      // When & Then
      mockMvc.perform(put(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(
                  TodoDto.UpdateRequest.of(UPDATED_TODO_TITLE, UPDATED_TODO_DESCRIPTION, true))))
          .andExpect(status().isForbidden())
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.PERMISSION_FORBIDDEN.getCode()));

      mockMvc.perform(delete(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token))
          .andExpect(status().isForbidden())
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.PERMISSION_FORBIDDEN.getCode()));

      mockMvc.perform(get(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token))
          .andExpect(status().isForbidden())
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.PERMISSION_FORBIDDEN.getCode()));
    }

    @DisplayName("목록 조회에는 로그인 회원의 할 일만 나온다")
    @Transactional
    @Test
    void getTodoList_onlyOwn() throws Exception {

      // Given: 다른 회원의 할 일 1건, 로그인 회원의 할 일 1건
      String otherTitle = "다른 회원의 할 일";
      todoService.insertTodo(
          TodoDto.InsertRequest.of(OTHER_MEMBER_ID, otherTitle, TODO_DESCRIPTION));
      Long ownTodoId = saveTodoAndReturnId(TODO_TITLE, TODO_DESCRIPTION);
      clearPersistenceContext();

      // When & Then
      mockMvc.perform(get(TODOS_BASE_URL)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data[?(@.title == '" + otherTitle + "')]").isEmpty())
          .andExpect(jsonPath("$.data[?(@.id == " + ownTodoId + ")]").isNotEmpty())
          .andExpect(jsonPath("$.data[?(@.member.id != " + MEMBER_ID + ")]").isEmpty());

      mockMvc.perform(get(TODOS_BASE_URL + "/paged")
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .param("title", otherTitle))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @DisplayName("completed 없이 등록하면 미완료로 등록된다")
    @Transactional
    @Test
    void insertTodo_withoutCompleted() throws Exception {
      mockMvc.perform(post(TODOS_BASE_URL)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .contentType(MediaType.APPLICATION_JSON)
              .content("{\"title\": \"" + TODO_TITLE + "\", \"description\": \"" + TODO_DESCRIPTION + "\"}"))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.completed").value(false))
          .andExpect(jsonPath("$.data.member.id").value(MEMBER_ID));
    }

    @DisplayName("요청 본문에 다른 회원 아이디를 넣어도 로그인 회원의 할 일로 등록된다")
    @Transactional
    @Test
    void insertTodo_ignoresMemberIdInBody() throws Exception {
      mockMvc.perform(post(TODOS_BASE_URL)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(
                  TodoDto.InsertRequest.of(OTHER_MEMBER_ID, TODO_TITLE, TODO_DESCRIPTION))))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.data.member.id").value(MEMBER_ID));
    }
  }

  @DisplayName("인증과 CORS")
  @Nested
  class TestSecurity {

    @DisplayName("토큰 없이 할 일 API 를 호출하면 401 AUTH_UNAUTHORIZED")
    @Test
    void todos_withoutToken_unauthorized() throws Exception {
      mockMvc.perform(get(TODOS_BASE_URL))
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.AUTH_UNAUTHORIZED.getCode()));

      mockMvc.perform(delete(TODOS_BASE_URL + "/1"))
          .andExpect(status().isUnauthorized());
    }

    @DisplayName("허용된 출처의 사전 요청에는 CORS 헤더를 내려준다")
    @Test
    void preflight_allowedOrigin() throws Exception {
      mockMvc.perform(options(TODOS_BASE_URL)
              .header(HttpHeaders.ORIGIN, "http://localhost:5173")
              .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
          .andExpect(status().isOk())
          .andExpect(header().string(
              HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"));
    }

    @DisplayName("허용되지 않은 출처의 사전 요청은 403")
    @Test
    void preflight_otherOrigin_forbidden() throws Exception {
      mockMvc.perform(options(TODOS_BASE_URL)
              .header(HttpHeaders.ORIGIN, "https://evil.example.com")
              .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
          .andExpect(status().isForbidden())
          .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getTodoList - 할 일 목록 조회")
  @Nested
  class TestGetTodoList {

    @Order(1)
    @DisplayName("getTodoList - 할 일 목록 조회 성공")
    @Transactional
    @Test
    void getTodoList_success() throws Exception {

      // Given
      setUpTodoList();
      clearPersistenceContext();

      // When
      ResultActions resultActions = mockMvc.perform(
          get(TODOS_BASE_URL)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .param("title", CONTAINS_TODO_TITLE)
              .param("description", CONTAINS_TODO_DESCRIPTION)
              .param("completed", "true")
      );

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andExpect(jsonPath("$.data").isNotEmpty())
          .andDo(print());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getPagedTodoList - 페이징된 할 일 목록 조회")
  @Nested
  class TestGetTodoLis {

    @Order(1)
    @DisplayName("getPagedTodoList - 페이징된 할 일 목록 조회 성공")
    @Transactional
    @Test
    void getPagedTodos_success() throws Exception {

      // Given
      setUpTodoList();
      clearPersistenceContext();

      // When
      ResultActions resultActions = mockMvc.perform(
          get(TODOS_BASE_URL + "/paged")
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .param("title", CONTAINS_TODO_TITLE)
              .param("description", CONTAINS_TODO_DESCRIPTION)
              .param("completed", "true")
              .param("page", "0")
              .param("size", "3")
              .param("sorts", "title,desc")
      );

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andExpect(jsonPath("$.data").isNotEmpty())
          .andDo(print());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("getTodo - 특정 할 일 조회")
  @Nested
  class TestGetTodo {

    @Order(1)
    @DisplayName("getTodo - 특정 할 일 조회 성공")
    @Transactional
    @Test
    void getTodo_success() throws Exception {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE, TODO_DESCRIPTION);
      clearPersistenceContext();

      // When
      ResultActions resultActions = mockMvc.perform(
          get(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
      );

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andExpect(jsonPath("$.data.id").value(todoId))
          .andExpect(jsonPath("$.data.title").value(TODO_TITLE))
          .andExpect(jsonPath("$.data.description").value(TODO_DESCRIPTION))
          .andExpect(jsonPath("$.data.member.id").value(MEMBER_ID))
          .andExpect(jsonPath("$.data.member.name").isNotEmpty())
          .andExpect(jsonPath("$.data.member.email").isNotEmpty())
          .andDo(print());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("insertTodo - 할 일 추가")
  @Nested
  class TestInsertTodo {

    @Order(1)
    @DisplayName("insertTodo - 할 일 추가 성공 - POST /todos")
    @Transactional
    @Test
    void insertTodo_success() throws Exception {

      // Given
      TodoDto.InsertRequest insertTodoRequest =
          TodoDto.InsertRequest.of(MEMBER_ID, TODO_TITLE, TODO_DESCRIPTION);

      // When
      ResultActions resultActions = mockMvc.perform(
          post(TODOS_BASE_URL)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(insertTodoRequest)));

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andExpect(jsonPath("$.data.member.id").value(insertTodoRequest.getMemberId()))
          .andExpect(jsonPath("$.data.title").value(insertTodoRequest.getTitle()))
          .andExpect(jsonPath("$.data.description").value(insertTodoRequest.getDescription()))
          .andExpect(jsonPath("$.data.completed").value(false))
          .andDo(print());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("updateTodo - 할 일 수정")
  @Nested
  class TestUpdateTodo {

    @Order(1)
    @DisplayName("updateTodo - 할 일 수정 성공")
    @Transactional
    @Test
    void updateTodo_success() throws Exception {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE, TODO_DESCRIPTION);
      TodoDto.UpdateRequest updateRequest = TodoDto.UpdateRequest.of(
          UPDATED_TODO_TITLE, UPDATED_TODO_DESCRIPTION, true);
      clearPersistenceContext();

      // When
      ResultActions resultActions = mockMvc.perform(
          put(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(updateRequest)));

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andExpect(jsonPath("$.data.id").value(todoId))
          .andExpect(jsonPath("$.data.title").value(UPDATED_TODO_TITLE))
          .andExpect(jsonPath("$.data.description").value(UPDATED_TODO_DESCRIPTION))
          .andExpect(jsonPath("$.data.completed").value(true))
          .andDo(print());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("deleteTodo - 할 일 삭제")
  @Nested
  class TestDeleteTodo {

    @Order(1)
    @DisplayName("deleteTodo - 할 일 삭제 성공")
    @Transactional
    @Test
    void deleteTodo_success() throws Exception {

      // Given
      Long todoId = saveTodoAndReturnId(TODO_TITLE, TODO_DESCRIPTION);
      clearPersistenceContext();

      // When
      ResultActions resultActions = mockMvc.perform(
          delete(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token));

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andDo(print());

      // 삭제된 할 일 재조회
      // When
      ResultActions findResultAction = mockMvc.perform(
          get(TODOS_BASE_URL + "/" + todoId)
              .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token));

      // Then
      findResultAction
          .andExpect(status().isNotFound())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.TODO_NOT_FOUND.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.TODO_NOT_FOUND.getMessage()))
          .andExpect(jsonPath("$.method").value(HttpMethod.GET.toString()))
          .andExpect(jsonPath("$.timestamp").isNotEmpty())
          .andDo(print());
    }
  }

  @Disabled
  private void clearPersistenceContext() {
    entityManager.flush();
    entityManager.clear();
  }

  @Disabled
  private void setUpTodoList() {
    for (int i = 1; i <= 5; i++) {
      String title = TODO_TITLE + " " + i;
      String description = TODO_DESCRIPTION + " " + i;
      boolean completed = i % 2 == 0;
      todoService.insertTodo(TodoDto.InsertRequest.of(MEMBER_ID, title, description, completed));
    }
  }

  @Disabled
  private Long saveTodoAndReturnId(String title, String description) {
    return todoService.insertTodo(
        TodoDto.InsertRequest.of(MEMBER_ID, title, description)).getId();
  }
}

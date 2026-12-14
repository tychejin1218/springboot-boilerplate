---
paths:
  - "src/test/java/**/*.java"
---
# 테스트 가이드

## 프레임워크

- **JUnit 5** (Jupiter)
- **AssertJ** (`assertThat`)
- **Spring Boot Test** (`@SpringBootTest`)
- **MockMvc** (Controller 테스트, `@AutoConfigureMockMvc`)
- **Testcontainers** (MySQL 8.0, Redis 7.0)

## 테스트 실행

```bash
# 단위 테스트만 실행 (@Tag("integration") 제외)
./gradlew test

# 통합 테스트 포함 (Docker 필요)
./gradlew test -Pintegration

# 테스트 + 커버리지 리포트 (BUNDLE 라인 커버리지가 0.60 미만이면 실패)
./gradlew clean test -Pintegration -Pcoverage

# 특정 테스트 클래스 실행
./gradlew test -Pintegration --tests "com.example.api.todo.service.TodoServiceTest"
```

> **참고**: `@Tag("integration")` 테스트는 `-Pintegration` 을 줄 때만 실행된다. `./gradlew build` 는 단위 테스트만, CI 는 `./gradlew build -Pintegration` 을 실행한다.
> 통합 테스트는 `support/IntegrationTestSupport` 가 Testcontainers 로 MySQL/Redis 를 띄우므로 `docker compose up` 없이 Docker 만 실행 중이면 된다.

## 테스트 구조

```
src/test/java/com/example/api/
├── support/IntegrationTestSupport.java           # 통합 테스트 공통 부모 (Testcontainers)
├── auth/controller/AuthControllerTest.java       # Controller MockMvc 테스트
├── member/
│   ├── controller/MemberControllerTest.java
│   ├── repository/MemberQueryRepositoryTest.java # QueryDSL Repository 테스트
│   └── service/MemberServiceTest.java            # Service 테스트 (실제 DB)
├── todo/                                         # member 와 같은 구성
├── domain/repository/                            # JPA Repository, Specification 테스트
├── common/
│   ├── component/RedisComponentTest.java         # Redis 연동 테스트
│   └── exception/ApiExceptionTest.java           # 단위 테스트 (Spring 없음)
└── config/                                       # DataSource, Jasypt 설정 테스트
```

새 테스트는 대상 클래스와 같은 패키지에 `{클래스명}Test.java` 로 둔다.

## 통합 테스트 공통 규칙

`@SpringBootTest` 테스트는 **반드시** `IntegrationTestSupport` 를 상속하고 `@Tag("integration")` 을 붙인다.

```java
@Slf4j
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class TodoServiceTest extends IntegrationTestSupport {
```

- `IntegrationTestSupport` 는 MySQL, Redis 컨테이너를 JVM 당 한 번만 띄우고 접속 정보를 `main.datasource.*`, `redis.stand-alone.*` 프로퍼티에 연결한다
- 스키마와 시드 데이터는 `docker/init-sample.sql` 을 쓴다. 시드 회원: `admin@example.com`(id 1), `user@example.com`(id 2), `tester@example.com`(id 3), 비밀번호는 모두 `password1!`
- DB 를 바꾸는 테스트 메서드에는 `@Transactional` 을 붙여 테스트 후 롤백한다
- JPA 로 넣은 데이터를 다시 조회하기 전에 영속성 컨텍스트를 비운다

```java
private void clearPersistenceContext() {
  entityManager.flush();
  entityManager.clear();
}
```

- 전체 컨텍스트가 필요 없으면 필요한 빈만 로드한다 (`@SpringBootTest(classes = {JasyptConfig.class})`). 컨테이너를 쓰지 않는 테스트에는 태그를 붙이지 않는다
- `System.out.println` 대신 `log.debug` 로 출력 (`@Slf4j`)

## 테스트 네이밍 규칙

### 메서드명

`동작_조건` 형태로 작성. 동작은 테스트 대상 메서드 이름이다.

| 예시 | 설명 |
|------|------|
| `getTodo_success` | 할 일 조회 성공 |
| `getTodo_notFoundId` | 존재하지 않는 아이디로 조회 |
| `insertMember_emailDuplicate` | 이메일 중복으로 추가 실패 |
| `selectPagedTodoList_withSorting` | 정렬 조건을 준 페이징 조회 |
| `selectTodoList_byTitle` | 제목 조건으로 목록 조회 |

> 테스트 메서드명의 언더스코어(`_`)는 Checkstyle 과 PMD(`junit5TestPattern`) 모두 허용한다.

### @DisplayName

한글로 테스트 목적을 적는다.

- `@Nested` 클래스: `"대상메서드 - 기능 설명"` (예: `"getTodo - 특정 할 일 조회"`)
- 메서드: 시나리오를 문장으로 (예: `"특정 할 일 조회 성공"`, `"존재하지 않는 할 일 아이디로 조회 실패"`)

## 테스트 패턴

### 구조: 대상 메서드별 @Nested

대상 메서드마다 `@Nested` 클래스(`Test{메서드명}`)를 두고, `@TestMethodOrder` + `@Order` 로 순서를 지정한다.
메서드 안은 `// Given`, `// When`, `// Then` 주석으로 나눈다.

### Service 테스트

실제 빈과 DB 로 검증한다.

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Slf4j
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class TodoServiceTest extends IntegrationTestSupport {

  private static final String TODO_TITLE_PREFIX = "할 일 제목";
  private static final String TODO_DESCRIPTION_PREFIX = "할 일 내용";

  @Autowired
  TodoService todoService;

  @Autowired
  TodoRepository todoRepository;

  @Autowired
  EntityManager entityManager;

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
      TodoDto.Response todoResponse = todoService.getTodo(todoId);

      // Then
      assertAll(
          () -> assertThat(todoResponse.getTitle()).isEqualTo(todoTitle),
          () -> assertThat(todoResponse.getDescription()).isEqualTo(todoDescription)
      );
    }
  }
}
```

- 테스트 데이터는 테스트 안에서(또는 `@BeforeEach`) JPA Repository 로 넣는다 — 다른 테스트가 만든 데이터에 기대지 않는다
- 단언은 AssertJ `assertThat`. 여러 값을 검증할 때는 `assertAll` 로 묶는다
- QueryDSL Repository 테스트(`TodoQueryRepositoryTest`)도 같은 구성이다

### 예외 테스트

`assertThrows` 로 예외를 받아 `ApiStatus` 까지 검증한다.

```java
@Order(2)
@DisplayName("존재하지 않는 할 일 아이디로 조회 실패")
@Transactional
@Test
void getTodo_notFoundId() {

  // Given
  Long notFoundId = 0L;

  // When
  ApiException apiException = Assertions.assertThrows(
      ApiException.class, () -> todoService.getTodo(notFoundId));

  // Then
  assertThat(apiException.getApiStatus()).isEqualTo(ApiStatus.TODO_NOT_FOUND);
}
```

### Controller MockMvc 테스트

Service 를 Mock 으로 바꾸지 않고 필터·Controller·Service·DB 를 모두 거친다.

```java
@Slf4j
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class TodoControllerTest extends IntegrationTestSupport {

  private static final String TODOS_BASE_URL = "/todos";
  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String BEARER_TOKEN_PREFIX = "Bearer ";
  private static final String PATH_STATUS_CODE = "$.statusCode";
  private static final String PATH_MESSAGE = "$.message";

  @Autowired
  MockMvc mockMvc;

  @Autowired
  AuthService authService;

  private String token;

  @BeforeEach
  void setUp() {
    this.token = authService.login(AuthDto.LoginRequest.builder()
        .email("tester@example.com")
        .password("password1!")
        .build()).getAccessToken();
  }

  @Order(1)
  @DisplayName("getTodo - 특정 할 일 조회 성공")
  @Transactional
  @Test
  void getTodo_success() throws Exception {

    // Given
    Long todoId = saveTodoAndReturnId("할 일 제목", "할 일 내용");

    // When
    ResultActions resultActions = mockMvc.perform(
        get(TODOS_BASE_URL + "/" + todoId)
            .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token));

    // Then
    resultActions
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.APPLICATION_JSON))
        .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
        .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
        .andDo(print());
  }
}
```

- `@AutoConfigureMockMvc` 는 `org.springframework.boot.webmvc.test.autoconfigure` 패키지 (Spring Boot 4.x 에서 위치가 바뀜)
- 요청 경로에는 context-path(`/api`)를 붙이지 않는다 (`/todos`)
- 인증이 필요한 API 는 시드 계정으로 `authService.login(...)` 해서 받은 토큰을 `Authorization: Bearer` 헤더에 넣는다
- 응답은 `$.statusCode`, `$.message` 를 `ApiStatus` 값과 비교하고, 데이터는 `$.data.필드명` 으로 검증한다
- 오류 응답은 HTTP 상태와 `ApiStatus` 코드를 함께 검증한다 (`status().isNotFound()` + `ApiStatus.TODO_NOT_FOUND.getCode()`)

### 단위 테스트 (Spring 없음)

Spring 빈이 필요 없는 클래스는 컨텍스트 없이 테스트하고 태그를 붙이지 않는다. `./gradlew test` 만으로 실행된다.

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("ApiException 단위 테스트")
class ApiExceptionTest {

  @Test
  @Order(1)
  @DisplayName("ApiStatus + 메시지 전달 - 사용자 정의 메시지 사용")
  void constructor_apiStatusAndMessage() { ... }
}
```

## JaCoCo 커버리지

`-Pcoverage` 옵션으로 테스트 실행 시 JaCoCo 리포트를 만들고 라인 커버리지 60% 를 검증한다. 통합 테스트가 대부분이므로 `-Pintegration` 과 함께 쓴다.

- **HTML 리포트**: `build/jacoco/html/index.html`
- **XML 리포트**: `build/jacoco/report.xml`

### 커버리지 측정 제외 대상

- `com/example/api/config/**` - 설정 클래스
- `com/example/api/domain/entity/**` - JPA Entity
- `com/example/api/**/dto/**` - DTO 클래스
- `com/example/api/ApiApplication.class` - 메인 클래스

## 테스트 범위

| 테스트 대상 | 방식 | 주요 검증 |
|------------|------|----------|
| Service | `@SpringBootTest` + `@Transactional` | 비즈니스 로직, 예외(`ApiStatus`), 실제 쿼리 |
| Controller | `@SpringBootTest` + `@AutoConfigureMockMvc` | HTTP 상태, JSON 응답 구조, 인증 |
| QueryDSL Repository | `@SpringBootTest` + `@Transactional` | 동적 조건, 페이징, 정렬 |
| JPA Repository | `@SpringBootTest` + `@Transactional` | 쿼리 메서드, Specification |
| Spring 없는 클래스 | JUnit 단독 | 생성자·메서드 동작 |

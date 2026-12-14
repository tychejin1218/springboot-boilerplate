# 테스트 유형별 상세 규칙

## 통합 테스트 (Service / Repository / Mapper)

```java
@Slf4j
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class XxxServiceTest extends IntegrationTestSupport {

  @Autowired
  XxxService xxxService;

  @Autowired
  XxxRepository xxxRepository;

  @Autowired
  EntityManager entityManager;

  private void clearPersistenceContext() {
    entityManager.flush();
    entityManager.clear();
  }
}
```

- `IntegrationTestSupport` 를 상속하면 Testcontainers 가 MySQL 8.0, Redis 7.0 컨테이너를 띄우고 접속 정보를 프로퍼티에 연결합니다.
  `docker compose up` 없이 Docker 만 실행 중이면 됩니다.
- `@Tag("integration")` 이 있어야 `./gradlew test` (단위 테스트만)에서 빠지고 `-Pintegration` 일 때 실행됩니다.
  태그를 빠뜨리면 Docker 가 없는 환경의 `./gradlew build` 가 실패합니다.
- 테스트 메서드에 `@Transactional` 을 붙여 끝난 뒤 자동 롤백되게 합니다.
- JPA Repository 로 데이터를 넣은 뒤 `clearPersistenceContext()` 를 호출합니다.
  flush 하지 않으면 INSERT 가 DB 에 반영되지 않아 MyBatis 쿼리가 데이터를 찾지 못하고,
  clear 하지 않으면 1차 캐시의 Entity 가 그대로 반환되어 실제 조회 쿼리를 검증하지 못합니다.
- 스키마와 시드는 `docker/init-sample.sql` 입니다. 시드 회원: `admin@example.com`(id 1), `user@example.com`(id 2), `tester@example.com`(id 3), 비밀번호 `password1!`.

## Controller MockMvc 테스트

```java
@Slf4j
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class XxxControllerTest extends IntegrationTestSupport {

  private static final String AUTHORIZATION_HEADER = "Authorization";
  private static final String BEARER_TOKEN_PREFIX = "Bearer ";

  @Autowired
  MockMvc mockMvc;

  @Autowired
  AuthService authService;

  @Autowired
  ObjectMapper objectMapper;

  private String token;

  @BeforeEach
  void setUp() {
    this.token = authService.login(AuthDto.LoginRequest.builder()
        .email("tester@example.com")
        .password("password1!")
        .build()).getAccessToken();
  }
}
```

- `@AutoConfigureMockMvc` 는 `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` 를 import 합니다 (Spring Boot 4.x 에서 패키지가 바뀜).
- `ObjectMapper` 는 `tools.jackson.databind.ObjectMapper` (Jackson 3.x) 입니다.
- Service 를 Mock 으로 바꾸지 않습니다. 보안 필터까지 포함한 실제 흐름을 검증합니다.
- 요청 경로에는 context-path(`/api`)를 붙이지 않습니다.

**응답 검증 패턴:**
```java
ResultActions resultActions = mockMvc.perform(
    post("/xxxs")
        .header(AUTHORIZATION_HEADER, BEARER_TOKEN_PREFIX + token)
        .contentType(MediaType.APPLICATION_JSON)
        .content(objectMapper.writeValueAsString(request)));

resultActions
    .andExpect(status().isOk())
    .andExpect(content().contentType(MediaType.APPLICATION_JSON))
    .andExpect(jsonPath("$.statusCode").value(ApiStatus.OK.getCode()))
    .andExpect(jsonPath("$.message").value(ApiStatus.OK.getMessage()))
    .andExpect(jsonPath("$.data.필드명").value(기댓값))
    .andDo(print());
```

**오류 응답 검증 패턴:**
```java
resultActions
    .andExpect(status().isNotFound())
    .andExpect(jsonPath("$.statusCode").value(ApiStatus.TODO_NOT_FOUND.getCode()))
    .andExpect(jsonPath("$.message").value(ApiStatus.TODO_NOT_FOUND.getMessage()))
    .andExpect(jsonPath("$.method").value(HttpMethod.GET.toString()))
    .andExpect(jsonPath("$.timestamp").isNotEmpty());
```

## 단위 테스트 (Spring 없음)

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("ApiException 단위 테스트")
class ApiExceptionTest { ... }
```

- Spring 빈이 필요 없는 클래스(예외, DTO 변환, 유틸)는 컨텍스트 없이 직접 생성해 검증합니다.
- `@Tag("integration")` 을 붙이지 않습니다. `./gradlew test` 와 `./gradlew build` 에서 항상 실행됩니다.
- 빈 하나만 필요하면 `@SpringBootTest(classes = {JasyptConfig.class})` 처럼 필요한 클래스만 로드합니다 (`JasyptConfigurationTest`).

## 예외 테스트

```java
// When
ApiException apiException = Assertions.assertThrows(
    ApiException.class, () -> todoService.getTodo(notFoundId));

// Then
assertThat(apiException.getApiStatus()).isEqualTo(ApiStatus.TODO_NOT_FOUND);
```

예외 타입만이 아니라 어떤 `ApiStatus` 로 실패했는지까지 검증합니다.
HTTP 상태는 `ApiStatus` 에 묶여 있으므로 따로 검증하지 않아도 됩니다.

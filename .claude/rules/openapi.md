---
paths:
  - "src/main/java/**/controller/**/*.java"
  - "src/main/java/**/dto/**/*.java"
  - "src/main/java/**/config/OpenApiConfig.java"
---
# OpenAPI (SpringDoc) 가이드

## 의존성

```gradle
implementation 'org.springdoc:springdoc-openapi-starter-webmvc-ui:3.2.1'
```

Spring Boot 4.x → springdoc-openapi 3.x 사용 (2.x는 Spring Boot 3.x 전용)

---

## 프로파일별 활성화

`environment-{profile}.yml` 의 `springdoc` 프로퍼티로 제어한다. `@Profile`은 사용하지 않는다.

| 프로파일 | Swagger UI | API Docs |
|----------|-----------|---------|
| local | 활성화 | 활성화 |
| dev | 활성화 | 활성화 |
| stg | 활성화 | 활성화 |
| prd | **비활성화** | **비활성화** |

```yaml
# environment-local.yml / environment-dev.yml / environment-stg.yml
springdoc:
  api-docs:
    path: /api-docs
    groups:
      enabled: true
  swagger-ui:
    path: /swagger-ui.html
    enabled: true
    groups-order: asc
    tags-sorter: alpha
    operations-sorter: alpha
    filter: true
    display-request-duration: true
    doc-expansion: none
  cache:
    disabled: true
  override-with-generic-response: false
  default-consumes-media-type: application/json;charset=UTF-8
  default-produces-media-type: application/json;charset=UTF-8

# environment-prd.yml
springdoc:
  api-docs:
    enabled: false
  swagger-ui:
    enabled: false
```

`application.yml` 에는 기본값이 없다. 프로파일을 새로 만들면 그 프로파일의 environment 파일에서 켜거나 꺼야 한다.

---

## OpenApiConfig 구조

**위치**: `config/OpenApiConfig.java`

- `customOpenApi()` — 문서 제목·버전, 서버 URL(`/api`), JWT Bearer 보안 스키마(`JWTAuth`)를 등록한다. Swagger 화면의 **Authorize** 에 `/auth/login` 으로 받은 액세스 토큰을 넣으면 인증이 필요한 API 를 호출할 수 있다
- `GroupedOpenApi` 빈 — `createGroupedApi(그룹명, 경로)` 로 만든다

```java
@Bean
public GroupedOpenApi signApi() {
  return createGroupedApi("auth-api", "/sign/**");
}
```

> 현재 등록된 그룹은 `auth-api`(`/sign/**`), `sample-api`(`/sample/**`) 둘이고, 실제 API 경로(`/auth/**`, `/members/**`, `/todos/**`)와 맞지 않는다.
> 그룹을 고치거나 추가할 때는 같은 방식으로 `createGroupedApi("{그룹명}-api", "/{경로}/**")` 를 쓴다.

Swagger 경로(`/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`)는 `SecurityConfig` 에서 인증 없이 열려 있다.

---

## ControllerDocs 인터페이스 패턴

Swagger 어노테이션은 Controller에 직접 작성하지 않는다.
`XXXControllerDocs` 인터페이스에 모든 Swagger 어노테이션을 정의하고, Controller가 implements한다.

```
XXXControllerDocs (interface)  ← @Tag, @Operation, @Parameter 등 Swagger 어노테이션 + Javadoc
XXXController (class)          ← implements XXXControllerDocs, @Override, Spring MVC 어노테이션
```

**위치**: `{패키지}/controller/{패키지명}ControllerDocs.java`

```java
/**
 * 할 일 API 문서 (Swagger)
 */
@Tag(name = "할 일 API", description = "할 일 조회·추가·수정·삭제")
public interface TodoControllerDocs {

  /**
   * 할 일 수정
   *
   * @param id      수정할 할 일 아이디
   * @param request 수정할 할 일 정보
   * @return 수정된 할 일 정보
   */
  @Operation(summary = "할 일 수정", description = "값이 있는 필드만 수정한다.")
  @Parameter(name = "id", description = "할 일 아이디", example = "1")
  BaseResponse<TodoDto.Response> updateTodo(Long id, TodoDto.UpdateRequest request);
}
```

```java
/**
 * 할 일 컨트롤러
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/todos")
public class TodoController implements TodoControllerDocs {

  @Override
  @PutMapping("/{id}")
  public BaseResponse<TodoDto.Response> updateTodo(
      @PathVariable Long id,
      @RequestBody TodoDto.UpdateRequest request) { ... }
}
```

### 규칙

- `@Tag`: 인터페이스에 1개. `name` 은 `"한글명 API"` 형식 (`"할 일 API"`, `"회원 API"`, `"인증 API"`)
- `@Operation`: 모든 메서드에 `summary`. 동작 조건이나 실패 코드처럼 덧붙일 내용이 있으면 `description`
  (예: `"이미 가입된 이메일이면 MEMBER_EMAIL_DUPLICATED(409)"`)
- `@Parameter(name, description, example)`: 경로 변수와 설명이 필요한 쿼리 파라미터에 메서드 레벨로 작성
- Javadoc은 `ControllerDocs`에만 작성 — `Controller` 의 `@Override` 메서드에는 쓰지 않는다
- Spring MVC 어노테이션(`@GetMapping`, `@RequestParam`, `@PathVariable`, `@RequestBody` 등)은 Controller에만 작성
- Controller 의 구현 메서드에는 `@Override` 를 붙인다 (PMD `MissingOverride`)
- 문서에 노출하지 않을 엔드포인트는 Controller 메서드에 `@Hidden` (`AuthController` 의 `/admin`, `/user` 예제)

---

## DTO에 @Schema 추가

`@RequestBody` 로 받는 요청 DTO 는 클래스와 필드에 `@Schema` 로 설명과 예시를 적는다.

```java
@Schema(description = "할 일 수정 요청 DTO")
@Getter
@Builder
@AllArgsConstructor(staticName = "of")
@NoArgsConstructor
@ToString
public static class UpdateRequest {

  @Schema(description = "수정할 제목", example = "Spring Boot 심화 학습")
  private String title;

  @Schema(description = "완료 여부", example = "true")
  private Boolean completed;
}
```

- 한 줄은 120자 이내 (Checkstyle LineLength 규칙). 길어지면 속성별로 줄을 나눈다

---

## 접근 URL (local 기준)

| 항목 | URL |
|------|-----|
| Swagger UI | `http://localhost:9091/api/swagger-ui.html` |
| API Docs JSON | `http://localhost:9091/api/api-docs` |

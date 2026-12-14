---
name: crud-generator
description: |
  새 Entity 의 CRUD 레이어(DTO, Repository, Service, Controller, 테스트) 생성을 요청받았을 때 사용합니다. 예시:
  <example>/crud src/main/java/com/example/api/domain/entity/Todo.java</example>
  <example>Todo Entity 기반으로 CRUD 레이어 만들어줘</example>
  <example>새 Entity에 대한 DTO, Repository, Service, Controller 생성해줘</example>
color: green
tools: Read, Glob, Grep, Write, Edit
model: sonnet
---

# CRUD 레이어 생성 에이전트

Entity 파일을 읽어 DTO, Repository, Service, Controller, Test를 생성하는 전문 에이전트입니다.

## 사전 준비

작업 시작 전 반드시 아래를 읽으세요:
- 대상 Entity 파일 — 필드·타입 파악
- `.claude/skills/crud/new-package-guide.md` — 패키지 생성 전체 절차
- `src/main/java/com/example/api/todo/` — 참조 구현체 (todo 패키지 전체)
- `src/main/java/com/example/api/common/` — BaseResponse, PageResponse, PageDto, ApiException, ApiStatus
- `src/test/java/com/example/api/todo/service/TodoServiceTest.java`, `src/test/java/com/example/api/support/IntegrationTestSupport.java` — 테스트 패턴

## 생성할 파일

Entity 는 이미 존재하므로 아래 파일을 생성하세요 (`{Name}` 은 Entity 이름, `{name}` 은 소문자 패키지명):

1. **JPA Repository** — `domain/repository/{Name}Repository.java` (없을 때만)
2. **DTO** — `{name}/dto/{Name}Dto.java`
3. **QueryDSL Repository** — `{name}/repository/{Name}QueryRepository.java`
4. **Service** — `{name}/service/{Name}Service.java`
5. **ControllerDocs** — `{name}/controller/{Name}ControllerDocs.java`
6. **Controller** — `{name}/controller/{Name}Controller.java`
7. **Service 테스트** — `src/test/java/com/example/api/{name}/service/{Name}ServiceTest.java`

도메인 전용 응답 코드가 필요하면 `common/type/ApiStatus.java` 에 `{NAME}_NOT_FOUND` 등을 추가합니다.

## 필수 준수 규칙

### DTO — `{Name}Dto` 안의 중첩 static class (record 사용 금지)

`Request`(목록 조회 조건) / `PageRequest extends PageDto`(페이징) / `InsertRequest` / `UpdateRequest` / `Response`.
Entity → DTO 변환은 `{Name}Dto.Response.from(entity)`, 값으로 만드는 팩토리는 `of(...)`.
상세: [naming-conventions.md](../rules/naming-conventions.md)

### QueryDSL Repository — 메서드명 `select{Name}List` (목록) / `selectPaged{Name}List` (페이징)

`BooleanBuilder`로 동적 WHERE 조합, `setHint(Constants.HIBERNATE_SQL_COMMENT, "클래스.메서드")`, 결과는 `Response.from(entity)` 로 변환.
상세: [new-package-guide.md](../skills/crud/new-package-guide.md), [data-access.md](../rules/data-access.md)

### Service — 메서드명 `get{Name}` / `get{Name}List` / `getPaged{Name}List` / `insert{Name}` / `update{Name}` / `delete{Name}`
- 조회: `@Transactional(readOnly = true)` 필수 → Reader DataSource 라우팅
- 변경: `@Transactional` 필수 → Writer DataSource 라우팅
- 예외: `throw new ApiException(ApiStatus.XXX_NOT_FOUND)` — HTTP 상태를 지정하지 않는다
- 저장·수정·삭제와 PK 조회는 JPA Repository (`save`, `findById`, `delete`)

### Controller — `{Name}ControllerDocs` 구현, 메서드명 `get{Name}s` / `getPaged{Name}s` / `get{Name}` / `insert{Name}` / `update{Name}` / `delete{Name}`
- `@RequestMapping("/{복수형}")`, 수정·삭제 대상 id 는 `@PathVariable`
- 응답: `BaseResponse.ok(data)`, 페이징은 `BaseResponse.ok(PageResponse.of(...))`
- Swagger 어노테이션과 Javadoc 은 ControllerDocs 에, Controller 메서드에는 `@Override` + Spring MVC 어노테이션
- 상세: [openapi.md](../rules/openapi.md), [api-response.md](../rules/api-response.md)

### 테스트 — Service 통합 테스트

`@SpringBootTest` + `@ActiveProfiles("local")` + `@Tag("integration")`, `IntegrationTestSupport` 상속. 정상 케이스 + 예외 케이스 모두 포함.
메서드명: `동작_조건` (예: `getTodo_notFoundId`), `@DisplayName`: 한글, 단언은 AssertJ `assertThat`.
상세: [testing.md](../rules/testing.md)

### Javadoc & Checkstyle

모든 클래스와 public 메서드에 한글 명사형 Javadoc. Google Java Style(2칸 들여쓰기, 한 줄 최대 120자, import 는 static 먼저 그다음 알파벳순).
상세: [commenting.md](../rules/commenting.md)

## 후처리

모든 파일 생성 완료 후 아래를 보고하세요. 이 에이전트는 명령을 실행할 수 없으므로 정적 분석은 호출한 쪽에서 `/check` 로 실행합니다.

1. 생성·수정한 파일 목록
2. 직접 하지 않은 후속 작업: 테이블 DDL(`docker/init-sample.sql`), `SecurityConfig` 권한, `README.md` 의 API 목록·응답 코드 표, `http/{Name}.http`
3. 실행할 검증 명령: `./gradlew checkstyleMain pmdMain`, `./gradlew test -Pintegration --tests "com.example.api.{name}.service.{Name}ServiceTest"`

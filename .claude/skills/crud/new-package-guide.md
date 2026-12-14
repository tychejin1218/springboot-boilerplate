# 새 패키지 생성 가이드

새 기능 패키지 추가 시 `todo` 패키지를 참조하여 아래 순서대로 진행한다 (MyBatis 는 `member/mapper`).

이 문서는 작업 절차다. `/crud` (`crud-generator` 에이전트)가 읽고, 직접 패키지를 만들 때도 이 순서를 따른다.
각 단계의 규칙 원본은 `.claude/rules/` 에 있다 (DTO: [naming-conventions.md](../../rules/naming-conventions.md), 데이터 접근: [data-access.md](../../rules/data-access.md),
ControllerDocs: [openapi.md](../../rules/openapi.md), 예외: [api-response.md](../../rules/api-response.md), 테스트: [testing.md](../../rules/testing.md)). 둘이 다르면 rules 를 따르고 이 문서를 고친다.

아래에서 `{Name}` 은 기능 이름(예: `Todo`), `{name}` 은 소문자(예: `todo`), `{names}` 는 URL 용 복수형(예: `todos`)이다.

## 1. 테이블 & Entity 생성

**테이블**: `docker/init-sample.sql` 에 DDL 추가 ([db-conventions.md](../../rules/db-conventions.md)). 이 파일은 다른 보일러플레이트 저장소와 함께 쓴다.

**Entity 위치**: `domain/entity/{Name}.java`

```java
/**
 * 할 일 엔티티
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "snake_case_table")
public class {Name} {
```

- PK: `@Id @GeneratedValue(strategy = GenerationType.IDENTITY)`
- 컬럼명이 필드명과 다르면 `@Column(name = "snake_case")`
- 다른 테이블은 id 필드(`Long memberId`)로 참조
- 참조: `domain/entity/Member.java`, `domain/entity/Todo.java`

## 2. DTO 생성

**위치**: `{name}/dto/{Name}Dto.java`

outer class 내 static class로 정의:

```java
/**
 * 할 일 요청·응답 DTO
 */
public class {Name}Dto {

  @Getter @Builder @AllArgsConstructor @NoArgsConstructor @ToString
  public static class Request {
    // 목록 조회 조건 + 정적 팩토리 of(...)
  }

  @Getter @Setter @SuperBuilder @AllArgsConstructor @NoArgsConstructor @ToString(callSuper = true)
  public static class PageRequest extends PageDto {
    // 페이징 조회 조건 + of(..., int page, int size, List<String> sorts)
  }

  @Schema(description = "... 추가 요청 DTO")
  @Getter @Builder @AllArgsConstructor @NoArgsConstructor @ToString
  public static class InsertRequest { ... }

  @Schema(description = "... 수정 요청 DTO")
  @Getter @Builder @AllArgsConstructor @NoArgsConstructor @ToString
  public static class UpdateRequest { ... }   // 대상 id 는 경로로 받으므로 넣지 않는다

  @Getter @Builder @AllArgsConstructor @NoArgsConstructor @ToString
  public static class Response {
    // 응답 필드
    public static {Name}Dto.Response from({Name} entity) { ... }
  }
}
```

- 실제 파일에서는 어노테이션을 한 줄에 하나씩 쓴다
- `@RequestBody` 로 받는 DTO 의 필드에는 `@Schema(description, example)`
- MyBatis 에서 쓸 DTO 는 `@Alias` 필수 (별칭은 프로젝트 전체에서 유일하게)

## 3. 데이터 접근 계층 (필요한 것만 선택)

### 3-1. JPA Repository (저장·수정·삭제, PK 조회)

**위치**: `domain/repository/{Name}Repository.java`

```java
/**
 * 할 일 리포지토리
 */
public interface {Name}Repository extends JpaRepository<{Name}, Long> {
  // Spring Data JPA Query Method
}
```

### 3-2. QueryDSL Repository (동적 쿼리, 페이징)

**위치**: `{name}/repository/{Name}QueryRepository.java`

```java
@Slf4j
@RequiredArgsConstructor
@Repository
public class {Name}QueryRepository {

  private final JPAQueryFactory jpaQueryFactory;

  // 목록 조회 — BooleanBuilder로 동적 조건
  public List<{Name}Dto.Response> select{Name}List({Name}Dto.Request request) {
    Q{Name} entity = Q{Name}.{name};
    BooleanBuilder builder = new BooleanBuilder();
    // if (StringUtils.hasText(request.getField())) builder.and(...);
    return jpaQueryFactory
        .selectFrom(entity)
        .where(builder)
        .orderBy(entity.id.desc())
        .setHint(Constants.HIBERNATE_SQL_COMMENT, "{Name}QueryRepository.select{Name}List")
        .fetch()
        .stream()
        .map({Name}Dto.Response::from)
        .toList();
  }

  // 페이징 조회 — TodoQueryRepository.selectPagedTodoList 참조
  public Page<{Name}Dto.Response> selectPaged{Name}List({Name}Dto.PageRequest pageRequest) { ... }
}
```

- `BooleanBuilder`로 동적 WHERE 조합
- Entity 로 조회한 뒤 `{Name}Dto.Response.from(entity)` 로 변환
- `setHint(Constants.HIBERNATE_SQL_COMMENT, "클래스.메서드")`로 SQL 추적
- 페이징: `pageRequest.pageRequest()` 의 offset/limit + 건수 쿼리 + `PageableExecutionUtils.getPage(...)`. 정렬 필드는 허용 목록만 매핑
- Q클래스가 없다는 컴파일 오류가 나면 `./gradlew compileJava`

### 3-3. MyBatis Mapper (네이티브 SQL)

**인터페이스 위치**: `{name}/mapper/{Name}Mapper.java`

```java
@Mapper
@Repository
public interface {Name}Mapper {
  List<XxxResponse> select{Name}s(XxxRequest request);
}
```

**XML 위치**: `resources/mapper/{name}/{Name}Mapper.xml`

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE mapper PUBLIC "-//mybatis.org//DTD Mapper 3.0//EN"
  "http://mybatis.org/dtd/mybatis-3-mapper.dtd">

<mapper namespace="com.example.api.{name}.mapper.{Name}Mapper">
  <select id="select{Name}s" parameterType="XxxRequest" resultType="XxxResponse">
    <!-- SQL -->
  </select>
</mapper>
```

- `parameterType` / `resultType`에는 `@Alias` 값 사용

## 4. Service 생성

**위치**: `{name}/service/{Name}Service.java`

```java
/**
 * 할 일 서비스
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class {Name}Service {

  private final {Name}Repository {name}Repository;            // JPA
  private final {Name}QueryRepository {name}QueryRepository;  // QueryDSL (필요시)
```

**메서드 네이밍**: `get{Name}`(단건) / `get{Name}List`(목록) / `getPaged{Name}List`(페이징) / `insert{Name}` / `update{Name}` / `delete{Name}`

**트랜잭션 규칙**:
- 조회: `@Transactional(readOnly = true)` → Reader DB 라우팅
- 변경: `@Transactional` → Writer DB 라우팅

**예외 처리**:
```java
// 단건 조회는 private 헬퍼로 모으고, 없으면 도메인 코드로 예외
private {Name} get{Name}Entity(Long id) {
  return {name}Repository.findById(id)
      .orElseThrow(() -> new ApiException(ApiStatus.XXX_NOT_FOUND));   // HTTP 상태는 ApiStatus 에 정의된 값
}
```

- 새 도메인이면 `ApiStatus` 에 `{NAME}_NOT_FOUND` 등을 추가하고 `README.md` 의 응답 코드 표도 고친다
- 수정은 값이 있는 필드만 setter 로 바꾼 뒤 `save`, 응답은 `{Name}Dto.Response.from(entity)`
- 추가·수정·삭제 모두 `{Name}Dto.Response` 를 반환한다 (`TodoService` 참조)

## 5. ControllerDocs 인터페이스 생성

**위치**: `{name}/controller/{Name}ControllerDocs.java`

Swagger 어노테이션은 Controller에 직접 작성하지 않는다.
`{Name}ControllerDocs` 인터페이스에 정의하고 Controller가 implements한다. Javadoc 도 여기에 쓴다.

```java
/**
 * 할 일 API 문서 (Swagger)
 */
@Tag(name = "할 일 API", description = "할 일 조회·추가·수정·삭제")
public interface {Name}ControllerDocs {

  /**
   * 할 일 단건 조회
   *
   * @param id 할 일 아이디
   * @return 할 일 정보
   */
  @Operation(summary = "할 일 단건 조회")
  @Parameter(name = "id", description = "할 일 아이디", example = "1")
  BaseResponse<{Name}Dto.Response> get{Name}(Long id);
}
```

## 6. Controller 생성

**위치**: `{name}/controller/{Name}Controller.java`

```java
/**
 * 할 일 컨트롤러
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/{names}")
public class {Name}Controller implements {Name}ControllerDocs {

  private final {Name}Service {name}Service;

  @Override
  @GetMapping
  public BaseResponse<List<{Name}Dto.Response>> get{Name}s(
      @RequestParam(value = "title", required = false) String title) {
    return BaseResponse.ok({name}Service.get{Name}List({Name}Dto.Request.of(title)));
  }

  @Override
  @GetMapping("/{id}")
  public BaseResponse<{Name}Dto.Response> get{Name}(@PathVariable Long id) {
    return BaseResponse.ok({name}Service.get{Name}(id));
  }

  @Override
  @PutMapping("/{id}")
  public BaseResponse<{Name}Dto.Response> update{Name}(
      @PathVariable Long id,
      @RequestBody {Name}Dto.UpdateRequest request) {
    return BaseResponse.ok({name}Service.update{Name}(id, request));
  }
}
```

- URL: `GET /{names}`, `GET /{names}/paged`, `GET /{names}/{id}`, `POST /{names}`, `PUT /{names}/{id}`, `DELETE /{names}/{id}`
- 응답: `BaseResponse.ok(data)`. 페이징은 `BaseResponse.ok(PageResponse.of(...))`
- 인터페이스 구현 메서드에 `@Override` 필수 (PMD 규칙)
- 요청 DTO 를 검증하려면 `@RequestBody @Valid` + DTO 필드에 `@NotBlank` 등
- Redis 캐시가 필요하면 `TodoController` 의 `getCacheOrDefault` / `evictCache` 를 참조

## 7. 주변 파일 갱신

- **권한**: `SecurityConfig` 에 없는 경로는 인증(JWT)이 필요하다. 인증 없이 열어야 하면 `requestMatchers(...).permitAll()` 에 추가
- **README.md**: "API 목록" 표, 새 응답 코드를 만들었다면 "응답 코드" 표, "프로젝트 구조" 트리
- **http/{Name}.http**: 요청 예제 (IntelliJ HTTP Client)

## 8. 테스트 작성

`/test` 스킬 또는 [testing.md](../../rules/testing.md) 를 따른다. `todo` 패키지의 `TodoServiceTest`, `TodoControllerTest`, `TodoQueryRepositoryTest` 가 기준이다.

## 9. 코드 포맷 & 정적 분석 검증

`/check` 스킬을 실행한다 (JetBrains MCP 가 있으면 `reformat_file` 로 정렬 후 검증).

```bash
./gradlew checkstyleMain pmdMain
```

- Google Checkstyle: 2칸 들여쓰기, 한 줄 최대 120자, import 순서
- PMD: 커스텀 규칙셋 (`config/pmd/custom-ruleset.xml`)

## 체크리스트

| # | 항목 | 확인 |
|---|------|------|
| 1 | 테이블 DDL → `docker/init-sample.sql` |  |
| 2 | Entity → `domain/entity/`에 위치 |  |
| 3 | JPA Repository → `domain/repository/`에 위치 |  |
| 4 | QueryDSL Repository → `{name}/repository/{Name}QueryRepository` |  |
| 5 | MyBatis Mapper → `{name}/mapper/` + `resources/mapper/{name}/` (+ DTO `@Alias`) |  |
| 6 | DTO → `{name}/dto/{Name}Dto` 중첩 static class, `Response.from(entity)` |  |
| 7 | Service 조회 → `@Transactional(readOnly = true)` |  |
| 8 | Service 변경 → `@Transactional` |  |
| 9 | ControllerDocs 인터페이스 생성 (Swagger 어노테이션 + Javadoc) |  |
| 10 | Controller `implements ControllerDocs` + `@Override` |  |
| 11 | Controller 응답 → `BaseResponse.ok()` / `PageResponse.of()` |  |
| 12 | 예외 → `ApiException(ApiStatus.XXX)`, 새 코드는 README 표에 추가 |  |
| 13 | Javadoc 작성 (클래스·public 메서드, 한글, 명사형 종결) |  |
| 14 | `SecurityConfig` 권한, README API 목록, `http/` 예제 갱신 |  |
| 15 | 테스트: `IntegrationTestSupport` 상속 + `@Tag("integration")` |  |
| 16 | Checkstyle + PMD 통과 |  |

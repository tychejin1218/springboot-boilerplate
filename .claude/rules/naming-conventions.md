---
paths:
  - "src/main/java/**/*.java"
---
# 네이밍 컨벤션

## 파일명 Suffix

| Suffix | 용도 | 예시 |
|--------|------|------|
| `XXXController` | REST 요청/응답 처리 | `TodoController` |
| `XXXControllerDocs` | Swagger 문서용 인터페이스 | `TodoControllerDocs` |
| `XXXService` | 비즈니스 로직 | `TodoService` |
| `XXXDto` | 데이터 전송 객체 (중첩 static class 포함) | `TodoDto` |
| `XXXRepository` | JPA Repository (`domain/repository/`) | `TodoRepository` |
| `XXXQueryRepository` | QueryDSL Repository (`{패키지}/repository/`) | `TodoQueryRepository` |
| `XXXMapper` | MyBatis 매퍼 인터페이스 | `MemberMapper` |

Entity 는 접미사 없이 짓는다 (`Member`, `Todo`).

## Controller / Service 메서드 Prefix

| Prefix | 용도 | 예시 |
|--------|------|------|
| `getXXX` | 조회 | `getTodo()` |
| `insertXXX` | 저장 | `insertTodo()` |
| `updateXXX` | 수정 | `updateTodo()` |
| `deleteXXX` | 삭제 | `deleteTodo()` |
| `buildXXX` | 빌더로 객체 생성 | |

목록·페이징 조회 이름은 계층마다 아래처럼 쓰고 있다. 새 코드는 같은 계층의 기존 이름을 따른다.

| 계층 | 단건 | 목록 | 페이징 |
|------|------|------|--------|
| Controller | `getTodo` | `getTodos` | `getPagedTodos` |
| Service | `getTodo` | `getTodoList` | `getPagedTodoList` |
| QueryDSL Repository | — | `selectTodoList` | `selectPagedTodoList` |
| MyBatis Mapper | `selectMember` | `selectMembers` | — |

## Mapper / Repository 메서드 Prefix

| Prefix | 용도 | 예시 |
|--------|------|------|
| `selectXXX` | 단일행 조회 | `selectMember()` |
| `selectXXXs` / `selectXXXList` | 다중행 조회 (Mapper / QueryDSL Repository) | `selectMembers()`, `selectTodoList()` |
| `selectXXXCount` | 건수 조회 | |
| `insertXXX` / `insertXXXs` | 단일행 / 다중행 저장 | `insertMember()` |
| `updateXXX` / `updateXXXs` | 단일행 / 다중행 수정 | `updateMember()` |
| `deleteXXX` | 삭제 | `deleteMember()` |

JPA Repository(`domain/repository/`)는 Spring Data 쿼리 메서드 이름(`findByEmail`, `findAllBy...`)을 그대로 쓴다.

## DTO 네이밍

DTO는 기능별 `XXXDto` 한 파일 안에 **중첩 static class**로 정의한다. 중첩 클래스 이름에는 기능 이름을 다시 붙이지 않는다.

```java
public class TodoDto {
  public static class Request { ... }                       // 목록 조회 조건
  public static class PageRequest extends PageDto { ... }   // 페이징 조회 조건 (page, size, sorts 상속)
  public static class InsertRequest { ... }                 // 추가 요청
  public static class UpdateRequest { ... }                 // 수정 요청 (대상 id 는 경로로 받는다)
  public static class Response { ... }                      // 응답
}
```

- 행위가 CRUD 가 아니면 행위 이름을 붙인다: `AuthDto.LoginRequest`, `AuthDto.RegisterRequest`, `AuthDto.TokenResponse`
- MyBatis 에서 쓰는 DTO 는 `@Alias` 로 타입 별칭을 지정한다. 별칭은 프로젝트 전체에서 유일해야 하므로 `SampleDto.MemberRequest`(`@Alias("MemberRequest")`) 처럼 대상 이름을 붙인다
- 검증이 필요한 요청 DTO 는 필드에 `@NotBlank`, `@Email`, `@Size` 등을 붙이고 Controller 파라미터에 `@Valid` 를 붙인다 (`AuthDto`, `AuthController`)

## DTO Lombok 사용 규칙

DTO의 getter/constructor는 직접 작성하지 않고 Lombok 어노테이션을 사용한다.

| 클래스 유형 | 어노테이션 |
|-----------|-----------|
| 요청·응답 DTO | `@Getter` `@Builder` `@AllArgsConstructor` `@NoArgsConstructor` `@ToString` |
| `PageDto` 를 상속한 `PageRequest` | `@Getter` `@Setter` `@SuperBuilder` `@AllArgsConstructor` `@NoArgsConstructor` `@ToString(callSuper = true)` |

```java
@Getter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@ToString
public static class UpdateRequest {

  private String email;
  private String name;

  public static MemberDto.UpdateRequest of(String email, String name) {
    return UpdateRequest.builder()
        .email(email)
        .name(name)
        .build();
  }
}
```

## 정적 팩토리 메서드 네이밍

| 메서드명 | 용도 | 예시 |
|---------|------|------|
| `from(entity)` | Entity 를 받아 응답 DTO 로 변환 | `MemberDto.Response.from(member)`, `TodoDto.Response.from(todo, member)` |
| `of(field1, field2, ...)` | 값으로 직접 인스턴스 생성 | `TodoDto.Request.of(title, completed)` |

```java
// from - 타입 변환 (Entity → DTO)
public static MemberDto.Response from(Member member) {
  return MemberDto.Response.builder()
      .id(member.getId())
      .name(member.getName())
      .email(member.getEmail())
      .build();
}

// of - 값으로 직접 생성, 오버로딩으로 시그니처 분리
public static TodoDto.Request of(String title, Boolean completed) {
  return TodoDto.Request.builder()
      .title(title)
      .completed(completed)
      .build();
}
```

- 필드를 순서대로 받는 `of` 만 필요하면 `@AllArgsConstructor(staticName = "of")` 를 쓴다 (`TodoDto.UpdateRequest`)
- 매핑 라이브러리(MapStruct 등)는 쓰지 않는다
- Controller·Service 에서 DTO 를 만들 때는 `.builder()` 를 직접 쓰지 않고 DTO 의 `of`/`from` 을 호출한다

```java
return BaseResponse.ok(todoService.getTodoList(TodoDto.Request.of(title, completed)));
```

## API URL 설계 규칙

| 규칙 | 예시 |
|------|------|
| 자원 경로는 복수형 명사, 소문자 | `/todos`, `/members` |
| 단건은 `/{id}` | `/todos/{id}` |
| 페이징 조회는 `/paged` | `/todos/paged` |
| 수정·삭제 대상 id 는 본문이 아니라 경로로 받는다 | `PUT /todos/{id}`, `DELETE /todos/{id}` |
| 자원으로 표현하기 어려운 동작만 동사 사용 | `/auth/login`, `/auth/register` |
| 마지막 슬래시 금지 | `/todos` |

### HTTP Method 사용 원칙

| Method | 동작 | URL 예시 |
|--------|------|---------|
| `GET` | 조회 | `GET /todos`, `GET /todos/{id}` |
| `POST` | 생성 | `POST /todos` |
| `PUT` | 수정 (값이 있는 필드만 반영) | `PUT /todos/{id}` |
| `DELETE` | 삭제 | `DELETE /todos/{id}` |

### Query Parameters vs Request Body

- `GET` → Query Parameters (camelCase)
  ```
  GET /todos/paged?page=1&size=10&sorts=id,desc
  ```
- `POST`, `PUT` → Request Body (JSON, camelCase)

API 를 추가하면 `README.md` 의 "API 목록" 표와 `http/` 디렉터리의 요청 예제(`Todo.http` 등)도 함께 고친다.

## Entity 네이밍

테이블·컬럼 이름은 [db-conventions.md](db-conventions.md), Entity 어노테이션은 [data-access.md](data-access.md) 의 "Entity 작성 규칙" 을 따른다.

## 코드 스타일

- 의존성 주입: `@RequiredArgsConstructor` + `private final` 필드 (생성자 주입)
- 로깅: `@Slf4j` (Lombok)
- Jackson: `tools.jackson` 패키지 사용 (Jackson 3.x)
- 한 줄 최대 120자, import 는 static 먼저 그다음 알파벳순, 2칸 들여쓰기. Checkstyle(Google Style)이 검사하므로 `./gradlew checkstyleMain` 결과를 따른다

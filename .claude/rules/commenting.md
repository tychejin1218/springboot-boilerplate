---
paths:
  - "src/main/java/**/*.java"
---
# 주석 가이드

## Javadoc 기본 규칙

- **명사형** 종결: `~설정`, `~조회`, `~생성`으로 끝맺음 (마침표 없음)
- 모든 클래스와 `public` 메서드에 Javadoc 작성
- `private` 메서드는 로직이 복잡한 경우에만 작성
- **한글**로 작성

> Checkstyle 은 Javadoc 누락을 검사하지 않는다 (`google-checkstyle.xml` 에서 `MissingJavadocMethod` 등을 억제). 빌드가 통과해도 직접 확인한다.

## Javadoc 구조

```java
/**
 * 첫 줄: 메서드 역할을 명사형으로 요약
 *
 * <p>부가 설명이 필요한 경우 빈 줄 + {@code <p>} 태그로 분리
 *
 * @param paramName 파라미터 설명
 * @param <T>       제네릭 타입 설명
 * @return 반환값 설명
 */
```

### 태그

| 태그 | 작성 기준 |
|------|----------|
| 첫 줄 요약 | **항상** 작성 |
| `@param` | 파라미터가 있는 경우 |
| `@return` | `void` 가 아닌 경우 |
| `@throws` | checked 예외를 선언한 경우 |

### HTML 태그 사용 규칙

코드 포매터(자동 정렬)가 줄바꿈을 합칠 수 있으므로 HTML 태그로 문단을 구분:

| 태그 | 사용 시점 |
|------|----------|
| `<p>` | 부가 설명 문단 시작 (빈 줄 + `<p>`로 첫 줄 요약과 분리) |
| `<ul><li>` | 항목 나열 |
| `{@code ...}` | 코드 참조 (`null`, 어노테이션 등) |
| `{@link ...}` | 클래스/메서드 참조 |

### 부가 설명 (선택)

아래 경우에 첫 줄 아래에 추가 설명 작성:

- 사이드이펙트가 있는 경우 (캐시 저장 등)
- 그렇게 구현한 이유가 코드만으로 드러나지 않는 경우
- 주의사항이 있는 경우

## 예시

### 클래스 Javadoc

```java
/**
 * 할 일 서비스
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class TodoService {
```

### 일반 메서드

```java
/**
 * 할 일 목록 조회
 *
 * @param todoRequest 검색 조건
 * @return 할 일 목록
 */
@Transactional(readOnly = true)
public List<TodoDto.Response> getTodoList(TodoDto.Request todoRequest) {
```

### 부가 설명이 필요한 메서드 (p 태그)

```java
/**
 * 회원 추가
 *
 * <p>비밀번호는 암호화해 저장하고, 권한은 ROLE_USER 로 준다.
 *
 * @param insertMemberRequest 추가할 회원 정보
 * @return 추가된 회원 정보
 */
@Transactional
public MemberDto.Response insertMember(MemberDto.InsertRequest insertMemberRequest) {
```

### 제네릭 메서드

```java
/**
 * 데이터를 포함한 성공 응답 생성
 *
 * @param data 응답 데이터
 * @param <T>  응답 데이터 타입
 * @return 성공 응답
 */
public static <T> BaseResponse<T> ok(T data) {
```

### Controller

Javadoc 은 `XXXControllerDocs` 인터페이스의 메서드에 쓰고, 이를 구현한 `XXXController` 의 `@Override` 메서드에는 쓰지 않는다 ([openapi.md](openapi.md)).

```java
/**
 * 할 일 단건 조회
 *
 * @param id 할 일 아이디
 * @return 할 일 정보
 */
@Operation(summary = "할 일 단건 조회")
@Parameter(name = "id", description = "할 일 아이디", example = "1")
BaseResponse<TodoDto.Response> getTodo(Long id);
```

## 인라인 주석

- 복잡한 비즈니스 로직에 **왜(why)** 이렇게 했는지 작성
- **무엇(what)** 을 하는지는 코드로 충분히 표현되면 생략
- 한글로 작성

```java
// 이메일이 없을 때와 비밀번호가 틀렸을 때 같은 코드를 써서 가입 여부를 드러내지 않는다
AUTH_LOGIN_FAILED(HttpStatus.UNAUTHORIZED, "이메일 또는 비밀번호가 올바르지 않습니다."),
```

## TODO / FIXME 규칙

- `TODO`: 추후 구현 또는 개선 필요 시 → `// TODO: 임시로 허용`
- `FIXME`: 알려진 문제, 임시 처리
- 담당자/날짜는 Git 이력으로 추적 가능하므로 생략

## 주석 작성하지 않는 경우

- getter/setter, Lombok 생성 메서드 (`@Builder`, `@Getter` 등)
- `XXXControllerDocs` 를 구현한 Controller 의 `@Override` 메서드
- 테스트 메서드 (`@DisplayName` 으로 설명)

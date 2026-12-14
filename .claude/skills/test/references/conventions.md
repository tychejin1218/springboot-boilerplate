# 테스트 공통 컨벤션

## 메서드 네이밍

`동작_조건` 형식으로 작성합니다. 동작은 테스트 대상 메서드 이름입니다.
테스트 이름만 봐도 무엇을 검증하는지 알 수 있어야 실패했을 때 원인 파악이 빠릅니다.

예시: `getTodo_success`, `getTodo_notFoundId`, `insertMember_emailDuplicate`, `selectTodoList_byTitle`

## @DisplayName

한글로 작성합니다.
CI 리포트에서 실패한 테스트를 빠르게 파악하기 위해 의미 있는 문장으로 씁니다.

| 위치 | 형식 | 예시 |
|------|------|------|
| `@Nested` 클래스 | `"대상메서드 - 기능 설명"` | `"getTodo - 특정 할 일 조회"` |
| 테스트 메서드 | 시나리오 문장 | `"존재하지 않는 할 일 아이디로 조회 실패"` |

## 구조와 실행 순서

대상 메서드마다 `@Nested` 클래스(`Test{메서드명}`)를 두고, `@TestMethodOrder` + `@Order`로 순서를 명시합니다.

```java
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@DisplayName("getTodo - 특정 할 일 조회")
@Nested
class TestGetTodo {

  @Order(1)
  @DisplayName("특정 할 일 조회 성공")
  @Transactional
  @Test
  void getTodo_success() { ... }

  @Order(2)
  @DisplayName("존재하지 않는 할 일 아이디로 조회 실패")
  @Transactional
  @Test
  void getTodo_notFoundId() { ... }
}
```

## Given / When / Then

모든 테스트 메서드에 주석으로 세 구간을 명확히 구분합니다.
구간이 명확하면 어디서 실패했는지 즉시 알 수 있습니다.

```java
@Order(1)
@DisplayName("특정 할 일 조회 성공")
@Transactional
@Test
void getTodo_success() {

  // Given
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
```

## 단언

AssertJ `assertThat` 을 씁니다. 여러 값을 검증할 때는 `assertAll` 로 묶어 한 번에 모든 실패를 봅니다.

## 테스트 데이터

- 반복해서 쓰는 값은 클래스 상단의 `private static final` 상수로 둡니다 (`TODO_TITLE_PREFIX`, `PATH_STATUS_CODE` 등)
- 데이터 준비는 `setUpTodoList()`, `saveTodoAndReturnId(...)` 같은 private 헬퍼로 모읍니다
- 테스트 코드에서는 가독성을 위해 DTO·Entity 의 `.builder()` 를 직접 써도 됩니다

## 정상 + 예외 케이스

각 메서드마다 정상과 예외 케이스를 모두 작성합니다.
정상만 있으면 방어 코드가 실제로 동작하는지 검증하지 못합니다.

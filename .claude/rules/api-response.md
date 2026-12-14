---
paths:
  - "src/main/java/**/controller/**/*.java"
  - "src/main/java/**/service/**/*.java"
---
# API 응답 & 예외 처리

## 서버 설정

- **포트**: 9091
- **Context Path**: `/api`
- **Base URL**: `http://localhost:9091/api`

## 성공 응답

`BaseResponse<T>` 래퍼를 사용하여 응답 반환.

```java
// Controller에서 사용
@Override
@PostMapping
public BaseResponse<TodoDto.Response> insertTodo(@RequestBody TodoDto.InsertRequest request) {
  return BaseResponse.ok(todoService.insertTodo(request));   // 데이터가 있는 응답
  // return BaseResponse.ok();                               // 데이터가 없는 응답 (BaseResponse<Void>)
  // return BaseResponse.ok(response).message("커스텀 메시지");  // 메시지 커스텀
}
```

```json
{
  "statusCode": "OK",
  "message": "성공",
  "data": { "id": 1, "title": "..." }
}
```

### 페이징 응답

페이징 응답의 `data` 는 `PageResponse<T>` 다. Service 가 돌려준 `Page<T>` 를 Controller 에서 `PageResponse.of(...)` 로 바꾼다.

```java
Page<TodoDto.Response> paged = todoService.getPagedTodoList(
    TodoDto.PageRequest.of(title, description, completed, page, size, sorts));
return BaseResponse.ok(PageResponse.of(
    paged.getContent(), paged.getTotalElements(), paged.getNumber(), paged.getSize()));
```

- `PageResponse` 필드: `content`, `page`(0부터 시작), `size`, `totalElements`, `totalPages`, `last`
- 요청의 `page` 는 1부터 시작하고, 0 이하이면 첫 페이지로 처리한다 (`common/dto/PageDto`)

## 에러 응답

`ExceptionAdvice`(@RestControllerAdvice)에서 자동 처리. `ErrorResponse` 형식 반환.

```json
{
  "statusCode": "TODO_NOT_FOUND",
  "message": "존재하지 않는 할 일입니다.",
  "method": "GET",
  "path": "/api/todos/0",
  "timestamp": "20260101000000"
}
```

## 응답 코드 규칙 (ApiStatus enum)

- `statusCode` 에는 `ApiStatus` enum 이름이 그대로 들어간다 (`getCode()` = `name()`). 숫자 코드는 쓰지 않는다.
- **enum 이름은 클라이언트와 맺은 API 규약이다.** 이름을 바꾸면 그 코드를 비교하는 클라이언트도 함께 바꾼다.
- 코드 하나는 항상 같은 HTTP 상태로 나간다. HTTP 상태는 enum 에 정의하고, 예외를 던지는 곳에서는 지정하지 않는다.
- 명명:
  - 성공은 `OK` 하나
  - 도메인 접두: `AUTH_*`, `MEMBER_*`, `TODO_*` (새 도메인은 같은 방식으로 접두를 만든다)
  - 공통 접두: 도메인과 무관한 사유는 `VALIDATION_*`, `PERMISSION_*`, `RESOURCE_*`, `SYSTEM_*`
  - 접미: `*_NOT_FOUND`, `*_INVALID`, `*_DUPLICATED`, `*_FORBIDDEN`, `*_FAILED`
- 가입 여부처럼 드러나면 안 되는 정보는 코드로 구분하지 않는다. 예: 로그인 실패는 이메일이 없든 비밀번호가 틀리든 `AUTH_LOGIN_FAILED` 하나.

## 예외 발생 방법

```java
// 기본 (HTTP 상태와 메시지는 ApiStatus 에 정의된 값)
throw new ApiException(ApiStatus.TODO_NOT_FOUND);

// 메시지만 바꿀 때
throw new ApiException(ApiStatus.SYSTEM_CUSTOM_EXCEPTION, "상세 오류 메시지");

// 원인 예외를 남길 때
throw new ApiException(ApiStatus.SYSTEM_INTERNAL_ERROR, e);
```

## 새 응답 코드 추가 시

1. `ApiStatus.java` 의 알맞은 구역에 `도메인_사유(HttpStatus.XXX, "메시지")` 를 추가한다.
2. 범용 코드(`RESOURCE_NOT_FOUND` 등)로 충분하면 새로 만들지 않는다. 클라이언트가 구분해서 처리해야 하거나 사용자 메시지가 달라야 할 때만 만든다.
3. `README.md` 의 "응답 코드" 표에도 추가한다.

전체 목록과 메시지는 `src/main/java/com/example/api/common/type/ApiStatus.java` 를 본다.

## 처리되는 예외 목록

`ExceptionAdvice`에서 처리하는 예외:

| 예외 | HTTP 상태 | ApiStatus 코드 |
|------|-----------|----------------|
| `Exception` | 500 | `SYSTEM_INTERNAL_ERROR` |
| `ApiException` | ApiStatus 에 정의된 값 | 던진 ApiStatus |
| `AccessDeniedException` | 403 | `PERMISSION_FORBIDDEN` |
| `MethodArgumentNotValidException` | 400 | `VALIDATION_METHOD_ARGUMENT_INVALID` |
| `MissingServletRequestParameterException` | 400 | `VALIDATION_PARAMETER_MISSING` |
| `ConstraintViolationException` | 400 | `VALIDATION_CONSTRAINT_VIOLATED` |
| `MethodArgumentTypeMismatchException` | 400 | `VALIDATION_PARAMETER_TYPE_MISMATCH` |
| `NoHandlerFoundException` | 404 | `SYSTEM_NO_HANDLER_FOUND` |
| `HttpRequestMethodNotSupportedException` | 405 | `SYSTEM_METHOD_NOT_SUPPORTED` |
| `HttpMediaTypeNotSupportedException` | 415 | `SYSTEM_MEDIA_TYPE_NOT_SUPPORTED` |
| `HttpMessageNotReadableException` | 400 | `VALIDATION_MESSAGE_NOT_READABLE` |

보안 필터 단계의 오류는 `ExceptionAdvice` 까지 오지 않고 `config/security/` 에서 같은 `ErrorResponse` 형식으로 응답한다.

| 상황 | 처리 클래스 | HTTP 상태 | ApiStatus 코드 |
|------|------------|-----------|----------------|
| 토큰 없음·만료 등 인증 실패 | `JwtAuthenticationEntryPoint` | 401 | `AUTH_UNAUTHORIZED` |
| URL 권한 부족 | `JwtAccessDeniedHandler` | 403 | `PERMISSION_FORBIDDEN` |

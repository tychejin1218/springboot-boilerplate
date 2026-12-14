---
paths:
  - "src/main/java/**/entity/**/*.java"
  - "src/main/java/**/dto/**/*.java"
  - "src/main/java/**/service/**/*.java"
---
# 날짜/시간 처리 가이드

> **현재 상태**: `member`, `todo` 테이블과 Entity, DTO 에는 날짜/시간 필드가 없다.
> 아래는 지금 코드가 따르는 것만 적는다. 날짜 필드를 처음 추가할 때는 요청·응답 형식(타임존 포함 여부)을 먼저 정하고 이 파일에 적는다.

## 기본 원칙

- **DB·서버**: UTC 기준
- 현재 시각은 `LocalDateTime.now(ZoneOffset.UTC)` 로 구한다 (`ErrorResponse` 의 `timestamp`)

## 현재 코드가 따르는 것

| 항목 | 내용 |
|------|------|
| JDBC URL | `serverTimezone=UTC` (`datasource-{profile}.yml`, `IntegrationTestSupport`) |
| 오류 응답 `timestamp` | UTC, `yyyyMMddHHmmss` 문자열 (예: `20260101000000`) |
| 날짜 포맷 상수 | `Constants.DATE_FORMAT`(`yyyy-MM-dd`), `STANDARD_DATETIME_FORMAT`(`yyyy-MM-dd HH:mm:ss`), `DETAILED_DATETIME_FORMAT`(`yyyy-MM-dd HH:mm:ss.SSS`) |
| JWT 발급·만료 시각 | `Instant.now()` 기준 (`JwtTokenProvider`) |

## Jackson 3.x API 주의사항 (Spring Boot 4.x)

Jackson 클래스는 `tools.jackson` 패키지를 쓴다 (예: `tools.jackson.core.type.TypeReference`, `tools.jackson.databind.ObjectMapper`).
날짜 직렬화기를 직접 만들 때 Jackson 2.x 와 이름이 다르다.

| Jackson 2.x | Jackson 3.x |
|-------------|-------------|
| `JsonSerializer<T>` | `tools.jackson.databind.ValueSerializer<T>` |
| `SerializerProvider` | `tools.jackson.databind.SerializationContext` |
| `throws IOException` | 제거 (`JacksonException`은 unchecked) |

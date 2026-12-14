---
name: test
description: 지정된 클래스의 JUnit 5 테스트 코드를 생성합니다. Service, Controller(MockMvc), Repository 통합 테스트와 Spring 없는 단위 테스트 중 적합한 유형을 선택하여 작성합니다.
argument-hint: "<클래스명>"
---

# 테스트 코드 생성

지정된 클래스에 대한 테스트 코드를 작성해주세요.

## 사전 준비

시작 전 반드시 아래를 읽으세요:
- `.claude/rules/testing.md` — 테스트 전체 가이드
- [references/conventions.md](references/conventions.md), [references/test-types.md](references/test-types.md) — 공통 컨벤션과 유형별 상세 규칙
- `src/test/java/com/example/api/todo/` — 기존 테스트 패턴 참조 (`TodoServiceTest`, `TodoControllerTest`, `TodoQueryRepositoryTest`)
- `src/test/java/com/example/api/support/IntegrationTestSupport.java`
- 대상 클래스 소스 코드 전체 + 직접 의존하는 클래스 읽기

## 테스트 유형 선택

대상 클래스 성격에 따라 적합한 유형을 선택하세요:

| 대상 | 테스트 유형 | 주요 어노테이션 |
|------|-----------|--------------|
| Service | **통합 테스트** | `@SpringBootTest @ActiveProfiles("local") @Tag("integration")` + `IntegrationTestSupport` 상속 |
| Controller | **MockMvc 통합 테스트** | 위와 같음 + `@AutoConfigureMockMvc` |
| Repository (QueryDSL / JPA) | **통합 테스트** | Service 와 같음 |
| Mapper (MyBatis) | **통합 테스트** | Service 와 같음 |
| Spring 빈이 필요 없는 클래스 | **단위 테스트** | 없음 (태그도 붙이지 않음) |

## 필수 준수 규칙

### 공통
- `// Given` / `// When` / `// Then` 주석 구분 필수
- 정상 케이스 + 예외·엣지 케이스 모두 포함
- 메서드명: `동작_조건` (예: `getTodo_success`, `getTodo_notFoundId`)
- `@DisplayName`: 한글
- 대상 메서드별 `@Nested` 클래스 + `@TestMethodOrder(MethodOrderer.OrderAnnotation.class)` + `@Order` 순서 지정
- 단언은 AssertJ `assertThat`, 여러 값은 `assertAll` 로 묶기

### 통합 테스트 (Service / Repository / Mapper)
- `IntegrationTestSupport` 상속 + `@Tag("integration")` 필수 — Testcontainers 가 MySQL, Redis 를 띄운다
- DB 를 바꾸는 테스트 메서드에 `@Transactional` (자동 롤백)
- 테스트 데이터는 JPA Repository 로 넣고, 조회 전에 `entityManager.flush(); entityManager.clear();`
  - **이유**: MyBatis 와 QueryDSL 조회가 1차 캐시가 아닌 DB 의 값을 읽게 한다
- 시드 데이터(`docker/init-sample.sql`)의 회원은 써도 되지만, 건수처럼 시드 내용에 기대는 단언은 피한다

### Controller MockMvc 테스트
- `@AutoConfigureMockMvc` (`org.springframework.boot.webmvc.test.autoconfigure`) + `@Autowired MockMvc`
- Service 를 Mock 으로 바꾸지 않는다 — 실제 Service 와 DB 까지 거친다
- 요청 경로에 context-path(`/api`)를 붙이지 않는다
- 인증이 필요한 API 는 `authService.login(...)` 으로 받은 토큰을 `Authorization: Bearer` 헤더에 넣는다
- BaseResponse 구조 검증: `jsonPath("$.statusCode").value(ApiStatus.OK.getCode())`
- 데이터 검증: `jsonPath("$.data.필드명").value(기댓값)`

### 예외 테스트
```java
ApiException apiException = Assertions.assertThrows(
    ApiException.class, () -> todoService.getTodo(notFoundId));

assertThat(apiException.getApiStatus()).isEqualTo(ApiStatus.TODO_NOT_FOUND);
```

## 파일 위치

```
src/test/java/com/example/api/{패키지}/{계층}/{클래스명}Test.java
```

## 후처리

파일 생성 후:
1. JetBrains MCP 가 연결되어 있으면 `reformat_file`로 생성된 각 파일 정렬 (`projectPath`는 저장소 루트의 절대 경로)
2. 생성한 테스트 실행: `./gradlew test -Pintegration --tests "{테스트 클래스 FQCN}"` (Docker 필요. 단위 테스트는 `-Pintegration` 없이)
3. `./gradlew checkstyleMain pmdMain checkstyleTest pmdTest` 실행
4. 오류 발생 시 분석하여 수정 후 재실행

---

대상 클래스: $ARGUMENTS

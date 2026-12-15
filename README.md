# Spring Boot 보일러플레이트 (MVC)

[![CI](https://github.com/tychejin1218/springboot-boilerplate/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tychejin1218/springboot-boilerplate/actions/workflows/ci.yml)

백엔드 API 서비스 개발을 위한 Spring Boot(MVC) 보일러플레이트 프로젝트입니다.
JWT 인증, Redis 캐시, JPA/QueryDSL/MyBatis 다중 데이터 접근, Read/Write DataSource 분리가 사전 구성되어 있습니다.

같은 규칙을 쓰는 보일러플레이트: [spring-react-boilerplate](https://github.com/tychejin1218/spring-react-boilerplate)(백엔드 + React),
[kotlin-springboot-boilerplate](https://github.com/tychejin1218/kotlin-springboot-boilerplate)(Kotlin),
[spring-webflux-boilerplate](https://github.com/tychejin1218/spring-webflux-boilerplate)(WebFlux + R2DBC)

---

## 기술 스택

| 분류 | 기술 |
|------|------|
| 언어 / 프레임워크 | Java 25, Spring Boot 4.2.0 |
| 빌드 | Gradle 9.9.3 |
| 데이터베이스 | MySQL 8.0 (Read/Write 분리) |
| ORM / 쿼리 | JPA + QueryDSL 7.7 (OpenFeign fork) + MyBatis 4.1.0 |
| 캐시 | Redis 7.0 (`local` 은 단일 노드, `dev`/`stg`/`prd` 는 클러스터) |
| 인증 | JWT (JJWT 0.13.0) + Spring Security, 액세스·리프레시 토큰 (리프레시 토큰은 Redis 보관) |
| 운영 | Spring Boot Actuator (헬스 체크), 요청 추적 ID 로그, Dockerfile |
| 설정 암호화 | Jasypt 6.0.0 (PBEWITHHMACSHA512ANDAES_256) |
| API 문서 | SpringDoc OpenAPI 3.2.1 (Swagger UI) |
| 코드 품질 | Checkstyle 12.3.1 (Google Style) + PMD 7.21.0 + JaCoCo 0.8.14 |
| 테스트 | JUnit 5 + AssertJ + Testcontainers (MySQL, Redis) |

---

## 프로젝트 구조

```
src/main/java/com/example/api/
├── ApiApplication.java
├── common/                  # 공통 모듈
│   ├── advice/              # ExceptionAdvice (전역 예외 핸들러)
│   ├── component/           # RedisComponent
│   ├── constants/           # Constants
│   ├── dto/                 # CustomUser, PageDto
│   ├── exception/           # ApiException
│   ├── interceptor/         # SampleInterceptor
│   ├── response/            # BaseResponse<T>, ErrorResponse, PageResponse<T>
│   ├── service/             # CustomUserDetailService
│   └── type/                # ApiStatus enum
├── config/                  # 설정 클래스
│   ├── security/            # SecurityConfig, JwtAuthenticationFilter, JwtTokenProvider
│   ├── web/                 # TraceIdFilter (요청 추적 ID)
│   ├── JasyptConfig.java
│   ├── MainDataSourceConfig.java
│   ├── OpenApiConfig.java
│   ├── RedisConfig.java
│   └── WebMvcConfig.java
├── domain/                  # 도메인 공통
│   ├── entity/              # Member, Todo, TodoDynamic (JPA Entity)
│   └── repository/          # MemberRepository, TodoRepository (JpaRepository), MemberSpecification
├── auth/                    # 인증 모듈
│   ├── controller/          # AuthController, AuthControllerDocs
│   ├── dto/                 # AuthDto
│   └── service/             # AuthService
├── member/                  # 회원 모듈
│   ├── controller/          # MemberController, MemberControllerDocs
│   ├── dto/                 # MemberDto
│   ├── mapper/              # MemberMapper (MyBatis)
│   ├── repository/          # MemberQueryRepository (QueryDSL)
│   └── service/             # MemberService
└── todo/                    # 할 일 모듈
    ├── controller/          # TodoController, TodoControllerDocs
    ├── dto/                 # TodoDto
    ├── repository/          # TodoQueryRepository (QueryDSL)
    └── service/             # TodoService
```

**아키텍처 흐름**

```
Controller → Service → Repository (QueryDSL) / Mapper (MyBatis) → Database
                     → domain/repository (JPA)
```

**Read/Write DataSource 분리**

- `@Transactional(readOnly = true)` → Reader DataSource
- `@Transactional` → Writer DataSource

---

## 로컬 개발 환경 설정

### 1. 사전 요구사항

- Java 25
- Docker / Docker Compose

### 2. Docker 실행 (공용 인프라)

```bash
docker compose up -d
```

`docker-compose.yml` 과 `docker/init.sql`, `docker/init-sample.sql` 은 네 보일러플레이트(springboot, spring-webflux, kotlin-springboot, spring-react)가 같은 내용으로 함께 씁니다.
어느 저장소에서 띄워도 같은 컨테이너를 쓰므로, 이미 떠 있으면 이 단계는 건너뛰어도 됩니다. 앱 포트는 모두 9091 이라 한 번에 하나만 실행합니다.
이 프로젝트는 그중 MySQL 의 `sample` DB 와 Redis 만 사용합니다.

| 컨테이너 | 포트 | 접속 정보 |
|---------|------|---------|
| MySQL 8.0 | 3306 | DB: `sample` (스키마와 시드: `docker/init-sample.sql`) |
| Redis 7.0 | 6379 | 인증 없음 |

시드 계정: `admin@example.com`, `user@example.com`, `tester@example.com`

### 3. 애플리케이션 실행

```bash
./gradlew bootRun
```

- 기본 프로파일: `local`
- 서버 포트: `9091`
- Context-path: `/api`
- 전체 base URL: `http://localhost:9091/api`
- 헬스 체크: `http://localhost:9091/api/actuator/health`

### 4. 컨테이너로 실행 (선택)

```bash
docker compose -f docker-compose.yml -f docker-compose.app.yml --profile app up -d --build
```

`Dockerfile` 로 이미지를 빌드해 공용 인프라와 같은 네트워크에서 `local` 프로파일로 띄웁니다. 포트는 9091 입니다.

---

## 환경 변수 / 프로파일

애플리케이션은 4개의 프로파일을 지원합니다.

| 프로파일 | 설명 | 로깅 |
|---------|------|------|
| `local` | 로컬 개발 | 콘솔 출력 |
| `dev` | 개발 서버 | 콘솔 출력 |
| `stg` | 스테이징 서버 | 파일 출력 |
| `prd` | 운영 서버 | 파일 출력 |

각 프로파일별 설정 파일 위치:

```
src/main/resources/
├── application.yml                         # 공통 설정 (포트, context-path, 프로파일 그룹)
├── logback-spring.xml                      # 로그 설정
├── mapper/                                 # MyBatis SQL
└── config/
    ├── datasource/
    │   ├── datasource-local.yml            # 로컬 DB, Redis 설정 (Docker)
    │   ├── datasource-dev.yml
    │   ├── datasource-stg.yml
    │   └── datasource-prd.yml
    └── environment/
        ├── environment-local.yml           # JWT, Jasypt, CORS, Swagger 설정
        ├── environment-dev.yml
        ├── environment-stg.yml
        └── environment-prd.yml
```

**필수 환경변수**

비밀값은 저장소에 두지 않고 환경변수로 주입합니다. 변수 목록은 [`.env.example`](./.env.example) 에 있습니다 (`.env` 는 커밋하지 않습니다).

| 환경 변수 | 설명 | local | dev / stg / prd |
|---------|------|-------|-----------------|
| `JWT_SECRET` | JWT 서명 키. 32바이트 이상 랜덤 Base64URL (예: `openssl rand -base64 48 \| tr '+/' '-_'`) | 더미 기본값 사용 가능 | 필수 (기본값 없음) |
| `JASYPT_ENCRYPTOR_PASSWORD` | Jasypt 마스터 키 (`ENC(...)` 값 복호화) | 로컬 전용 기본값 사용 가능 | 필수 (없으면 기동 실패) |
| `CORS_ALLOWED_ORIGINS` | CORS 허용 출처 (쉼표 구분) | 기본값 `http://localhost:5173,http://localhost:3000` | 필수 |

> 이전 버전에서 커밋된 Jasypt 키와 JWT 키는 git 히스토리에 그대로 남아 있습니다.
> 이 저장소를 실제 서비스에 쓴다면 키를 새로 생성하고, `datasource-*.yml` 의 `ENC(...)` 값도 새 키로 다시 암호화하세요.

---

## API 목록

자원 경로는 복수형으로 쓰고, 수정·삭제 대상은 경로의 `{id}` 로 받습니다. 요청 예제는 `http/` 디렉터리에 있습니다 (IntelliJ HTTP Client).

### 인증 API (`/api/auth`)

| 메서드 | 경로 | 설명 | 인증 필요 |
|-------|------|------|---------|
| POST | `/api/auth/register` | 회원가입 | X |
| POST | `/api/auth/login` | 로그인 (액세스·리프레시 토큰 발급) | X |
| POST | `/api/auth/token/refresh` | 토큰 재발급 (리프레시 토큰도 새 값으로 교체) | X |
| POST | `/api/auth/logout` | 로그아웃 (리프레시 토큰 삭제) | O |

- 액세스 토큰은 5분, 리프레시 토큰은 14일 동안 유효합니다 (`jwt.access-token-validity`, `jwt.refresh-token-validity`).
- 리프레시 토큰은 회원별로 Redis 에 하나만 보관합니다. 재발급하면 이전 값은 쓸 수 없고, 다른 곳에서 다시 로그인해도 이전 값은 무효가 됩니다.
- 리프레시 토큰으로는 API 를 호출할 수 없고, 액세스 토큰으로는 재발급받을 수 없습니다.
- 로그아웃해도 이미 발급된 액세스 토큰은 만료될 때까지 유효합니다.

### 회원 API (`/api/members`)

| 메서드 | 경로 | 설명 | 인증 필요 |
|-------|------|------|---------|
| GET | `/api/members` | 회원 목록 조회 | O |
| GET | `/api/members/paged` | 회원 목록 페이징 조회 | O |
| GET | `/api/members/{id}` | 회원 단건 조회 | O |
| POST | `/api/members` | 회원 추가 | O |
| PUT | `/api/members/{id}` | 회원 수정 | O |
| DELETE | `/api/members/{id}` | 회원 삭제 | O |

### 할 일 API (`/api/todos`)

| 메서드 | 경로 | 설명 | 인증 필요 |
|-------|------|------|---------|
| GET | `/api/todos` | 할 일 목록 조회 (본인 것만) | O |
| GET | `/api/todos/paged` | 할 일 목록 페이징 조회 (본인 것만) | O |
| GET | `/api/todos/{id}` | 할 일 단건 조회 (본인 것만, Redis 캐시) | O |
| POST | `/api/todos` | 할 일 추가 (로그인 회원으로 등록) | O |
| PUT | `/api/todos/{id}` | 할 일 수정 (등록한 회원만, 아니면 403) | O |
| DELETE | `/api/todos/{id}` | 할 일 삭제 (등록한 회원만) | O |

**인증 방식**: JWT Bearer Token (`Authorization: Bearer {accessToken}`)

---

## 응답 형식

- 성공 응답은 `BaseResponse` 로 반환합니다. 페이징 응답의 `data` 는 `PageResponse` 입니다.
- `ExceptionAdvice` 가 예외를 `ErrorResponse` 로 바꿔 반환합니다.
- 예외는 `throw new ApiException(ApiStatus.TODO_NOT_FOUND)` 처럼 던집니다. HTTP 상태는 `ApiStatus` 에 묶여 있어 던지는 곳에서 지정하지 않습니다.

```json
{"statusCode": "OK", "message": "성공", "data": {"id": 1, "title": "..."}}
```

```json
{"statusCode": "TODO_NOT_FOUND", "message": "존재하지 않는 할 일입니다.", "method": "GET", "path": "/api/todos/0", "timestamp": "20260101000000"}
```

### 응답 코드

`statusCode` 에는 `ApiStatus` enum 이름이 그대로 들어갑니다. 코드 하나는 항상 같은 HTTP 상태로 나갑니다.

| 코드 | HTTP | 메시지 |
|------|------|--------|
| `OK` | 200 | 성공 |
| `SYSTEM_CUSTOM_EXCEPTION` | 400 | 오류가 발생했습니다. 확인 후 다시 시도해주세요. |
| `VALIDATION_INVALID_REQUEST` | 400 | 유효하지 않은 요청입니다. |
| `PERMISSION_FORBIDDEN` | 403 | 허용되지 않은 요청입니다. |
| `RESOURCE_DUPLICATED` | 409 | 중복된 요청입니다. |
| `RESOURCE_NOT_FOUND` | 404 | 존재하지 않는 정보입니다. |
| `AUTH_UNAUTHORIZED` | 401 | 인증 정보가 유효하지 않습니다. 다시 로그인해주세요. |
| `AUTH_LOGIN_FAILED` | 401 | 이메일 또는 비밀번호가 올바르지 않습니다. |
| `MEMBER_NOT_FOUND` | 404 | 존재하지 않는 회원입니다. |
| `MEMBER_EMAIL_DUPLICATED` | 409 | 이미 가입된 이메일입니다. |
| `TODO_NOT_FOUND` | 404 | 존재하지 않는 할 일입니다. |
| `SYSTEM_INTERNAL_ERROR` | 500 | 내부 오류가 발생했습니다. |
| `VALIDATION_METHOD_ARGUMENT_INVALID` | 400 | 파라미터가 유효하지 않습니다. |
| `VALIDATION_PARAMETER_MISSING` | 400 | 필수 파라미터가 누락되었습니다. |
| `VALIDATION_CONSTRAINT_VIOLATED` | 400 | 파라미터 유효성 검사에 실패했습니다. |
| `VALIDATION_PARAMETER_TYPE_MISMATCH` | 400 | 파라미터 타입이 올바르지 않습니다. |
| `VALIDATION_MESSAGE_NOT_READABLE` | 400 | 읽을 수 있는 요청 정보가 없습니다. |
| `SYSTEM_NO_HANDLER_FOUND` | 404 | 요청한 URL을 찾을 수 없습니다. |
| `SYSTEM_METHOD_NOT_SUPPORTED` | 405 | 지원하지 않는 메서드입니다. |
| `SYSTEM_MEDIA_TYPE_NOT_SUPPORTED` | 415 | 지원되지 않는 미디어 타입입니다. |

---

## 명명 규칙

**패키지**

- `<기능>/controller` — `XXXController` 와 Swagger 문서용 `XXXControllerDocs` 인터페이스
- `<기능>/service`, `<기능>/dto` — 기능별 `XXXDto` 한 파일 안에 요청·응답을 중첩 클래스로 둡니다
- `<기능>/repository` — QueryDSL 처럼 조건이 많거나 동적 쿼리가 필요한 경우
- `<기능>/mapper` — MyBatis. SQL 은 `resources/mapper/` 아래에 둡니다
- `domain/entity`, `domain/repository` — 엔티티와 `JpaRepository`. 엔티티 이름에 `Entity` 접미사를 붙이지 않습니다 (`Member`, `Todo`)

**Controller, Service 메서드**

| 접두 | 용도 |
|------|------|
| `getXXX` | 조회 |
| `insertXXX` | 저장 |
| `updateXXX` | 수정 |
| `deleteXXX` | 삭제 |

**Mapper, Repository 메서드**

| 접두 | 용도 |
|------|------|
| `selectXXX` / `selectXXXs` | 단일행 / 다중행 조회 |
| `selectXXXCount` | 건수 조회 |
| `insertXXX` / `insertXXXs` | 단일행 / 다중행 저장 |
| `updateXXX` / `updateXXXs` | 단일행 / 다중행 수정 |

---

## 운영

### 헬스 체크 (Actuator)

| 경로 | 설명 | 인증 필요 |
|------|------|---------|
| `/api/actuator/health` | 상태(`UP`/`DOWN`). DB, Redis 연결을 함께 확인 | X |
| `/api/actuator/info` | 애플리케이션 정보 | X |

구성 요소별 상세는 인증된 요청에만 보여 주고, 그 밖의 Actuator 경로는 열지 않습니다.

### 요청 추적 ID

`TraceIdFilter` 가 요청마다 추적 ID 를 만들어 로그의 `[ ]` 자리에 찍고, 응답 헤더 `X-Trace-Id` 로 돌려줍니다.
요청에 `X-Trace-Id` 헤더가 있고 형식(영숫자·하이픈 64자 이하)에 맞으면 그 값을 이어서 씁니다.

```
2026-01-01 10:00:00.000  INFO 12345 --- [nio-9091-exec-1] [3f2a9c1b7d4e5f60] c.e.api.todo.service.TodoService : ...
```

---

## Swagger UI

| 항목 | URL |
|------|-----|
| Swagger UI | http://localhost:9091/api/swagger-ui.html |
| API Docs (JSON) | http://localhost:9091/api/api-docs |

> Swagger 화면 우상단 **Authorize** 버튼에 `/api/auth/login` 으로 받은 액세스 토큰을 입력하면 인증이 필요한 API 를 테스트할 수 있습니다.
> `prd` 프로파일에서는 Swagger 가 꺼져 있습니다.

---

## 코드 품질 검사

```bash
# Checkstyle 검사 (Google Style 기준, 한 줄 최대 120자)
./gradlew checkstyleMain

# PMD 정적 분석
./gradlew pmdMain

# 전체 정적 분석 (Checkstyle + PMD)
./gradlew checkstyleMain pmdMain
```

검사 결과 리포트 위치:
- Checkstyle: `build/checkstyle-output/checkstyle-report.xml`
- PMD: `build/pmd-output/pmd-report.xml`

설정 파일(`config/checkstyle/`, `config/pmd/custom-ruleset.xml`)은 spring-react-boilerplate, spring-webflux-boilerplate 와 같은 것을 씁니다.

---

## 테스트 실행

`@SpringBootTest` 통합 테스트는 `support/IntegrationTestSupport` 를 상속하고 `@Tag("integration")` 을 붙입니다. Testcontainers 로 MySQL, Redis 컨테이너를 띄워 실행합니다.
`docker compose up` 없이 Docker 만 실행 중이면 되고, 스키마와 시드 데이터는 `docker/init-sample.sql` 로 만듭니다.

```bash
# 단위 테스트
./gradlew test

# 통합 테스트 포함 (Docker 필요)
./gradlew test -Pintegration

# 테스트 + JaCoCo 커버리지 리포트 생성 (라인 커버리지 60% 미만이면 실패)
./gradlew clean test -Pintegration -Pcoverage
```

커버리지 리포트 위치:
- HTML: `build/jacoco/html/index.html`
- XML: `build/jacoco/report.xml`

단언은 AssertJ(`assertThat`)로 쓰고, 테스트 메서드 이름은 `동작_조건` 형식(`getTodo_notFoundId`)으로 짓습니다.

---

## 빌드

```bash
# 전체 빌드 (컴파일 + Checkstyle + PMD + 단위 테스트)
./gradlew build

# 통합 테스트 포함 (CI 와 같음)
./gradlew build -Pintegration

# 빌드 산출물
# build/libs/app.jar
```

GitHub Actions(`.github/workflows/ci.yml`)가 push 와 PR 마다 `./gradlew build -Pintegration` 을 실행합니다.

---

## Docker 볼륨 초기화

테이블 구조 변경 등으로 DB 를 초기화해야 할 때:

```bash
# 컨테이너 + 볼륨 삭제
docker compose down -v

# 재시작 (init.sql, init-sample.sql 자동 실행 → DB 재생성)
docker compose up -d
```

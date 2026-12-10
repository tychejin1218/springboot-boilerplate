## Spring Boot Backend Boilerplate

[![CI](https://github.com/tychejin1218/springboot-boilerplate/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/tychejin1218/springboot-boilerplate/actions/workflows/ci.yml)

## 목차

* [개요](#개요)
* [개발 환경](#개발-환경)
* [Library](#library)
* [필수 환경변수](#필수-환경변수)
* [Profile](#profile)
* [Package](#package)
* [API](#api)
* [Filename Prefix and Suffix](#Filename-Prefix-and-Suffix)
* [Method Prefix and Suffix](#Method-Prefix-and-Suffix)
* [Response Format](#Response-Format)
* [Response Code](#Response-Code)
* [Static Analysis Tools](#static-analysis-tools)
* [Test](#test)

---

### 개요

Spring Boot를 기반으로 한 Boilerplate 프로젝트입니다. 개발 초기 설정에 필요한 필수 구성 요소와 주요 라이브러리를 포함하고 있습니다.

### 개발 환경

- **IDE**: IntelliJ IDEA 2024.2
- **JDK**: 25
- **Spring Boot**: 4.2.0
- **Build Tool**: Gradle 9.3.0
- **MySQL**: Docker 컨테이너에서 실행 (`docker-compose.yml`, 호스트 포트 3306, `sample` DB)
- **Redis**: Docker 컨테이너에서 실행 (`docker-compose.yml`, 호스트 포트 6379). `local` 은 단일 노드, `dev`/`stg`/`prd` 는 클러스터에 접속
- **스키마와 샘플 데이터**: `docker/init-sample.sql`
- **로그 설정**: `logback-spring`을 사용하여 설정

#### 로컬 실행

`local` 프로파일은 `docker-compose.yml` 이 띄우는 MySQL, Redis 에 접속합니다.

`docker-compose.yml` 과 `docker/init.sql`, `docker/init-sample.sql` 은 네 보일러플레이트(springboot, spring-webflux, kotlin-springboot, spring-react)가 같은 내용으로 함께 씁니다.
어느 저장소에서 띄워도 같은 컨테이너를 쓰므로, 한 번 띄워 두면 네 프로젝트 모두 바로 실행됩니다. 앱 포트는 모두 9091 이라 한 번에 하나만 실행합니다.

```bash
# 인프라 실행 (최초 실행 시 docker/ 의 SQL 로 DB 와 시드 데이터 생성)
docker compose up -d

# 애플리케이션 실행 (http://localhost:9091/api, Swagger: /api/swagger-ui.html)
./gradlew bootRun

# 종료 + 데이터 삭제 (스키마와 시드 데이터를 다시 만들 때)
docker compose down -v
```

- 시드 계정: `admin@example.com`, `user@example.com`, `tester@example.com`

---

### Library

* **Spring Boot**
    - `spring-boot-starter-web`: 웹 애플리케이션 개발을 위한 기본 설정과 의존성 제공
    - `spring-boot-starter-aspectj`: AOP(Aspect-Oriented Programming) 지원 (Boot 4 에서 `spring-boot-starter-aop` 에서 이름 변경)
    - `spring-boot-starter-validation`: 데이터 유효성 검증 지원
    - `spring-boot-starter-security`: 보안 기능 제공
    - `spring-boot-configuration-processor`: 애플리케이션 구성 프로세서
    - `spring-boot-starter-tomcat`: 임베디드 Tomcat 지원 (runtime 전용)
    - `spring-boot-starter-test`, `spring-boot-starter-webmvc-test`, `spring-security-test`: 테스트 지원

* **Jasypt**
    - `jasypt-spring-boot-starter`: 속성값 암호화를 위한 기능 제공

* **Database**
    - `mybatis-spring-boot-starter`: MyBatis 통합 지원
    - `spring-boot-starter-data-jpa`: Spring Data JPA 지원
    - `mysql-connector-j`: MySQL 데이터베이스 커넥터

* **QueryDSL** (OpenFeign fork `io.github.openfeign.querydsl` 7.x, 패키지명은 `com.querydsl.*` 그대로)
    - `querydsl-core`: QueryDSL의 주요 기능 모듈
    - `querydsl-jpa`: QueryDSL JPA 모듈
    - `querydsl-apt`: QueryDSL 어노테이션 프로세서
    - `jakarta.persistence-api`: Jakarta Persistence API
    - `jakarta.annotation-api`: Jakarta 어노테이션 API

* **Redis**
    - `spring-boot-starter-data-redis`: Redis 연동을 위한 기본 설정 및 지원

* **Lombok**
    - `lombok`: 반복적인 코드를 줄이기 위한 어노테이션 제공 (compileOnly 및 테스트 조합 사용)

* **JJWT**
    - `jjwt-api`: JWT 기능 제공
    - `jjwt-impl`: JWT 구현체 라이브러리 (runtime 전용)
    - `jjwt-jackson`: JWT와 Jackson 통합 라이브러리 (runtime 전용)

* **SpringDoc OpenAPI**
    - `springdoc-openapi-starter-webmvc-ui`: Swagger UI 와 OpenAPI 문서 제공

* **Testcontainers**
    - `testcontainers`: 통합 테스트에서 MySQL, Redis 컨테이너 실행

---

### 필수 환경변수

시크릿은 저장소에 두지 않고 환경변수로 주입합니다. 변수 목록은 루트의 `.env.example` 을 참고합니다 (`.env` 는 커밋하지 않음).

| 변수 | 용도 | local | dev / stg / prd |
|------|------|-------|-----------------|
| `JWT_SECRET` | JWT 서명 키 (32바이트 이상 랜덤 Base64URL, 예: `openssl rand -base64 48 \| tr '+/' '-_'`) | 더미 기본값 사용 가능 | 필수 (기본값 없음) |
| `JASYPT_ENCRYPTOR_PASSWORD` | Jasypt 마스터 키 (`ENC(...)` 값 복호화) | 로컬 전용 기본값 사용 가능 | 필수 (기본값 없음, 없으면 기동 실패) |

> **주의**: 이전 버전에서 커밋된 Jasypt 키와 JWT 키는 git 히스토리에 그대로 남아 있습니다.
> 이 템플릿을 복제해 사용하는 팀은 반드시 자체 키를 새로 생성하고, `datasource-*.yml` 의 `ENC(...)` 값도 새 키로 다시 암호화해야 합니다.

---

### Profile

* `application.yml`
    * `spring.profiles.active`는 `local`, `dev`, `stg`, `prd`로 구분
    * `spring.profiles.active` 값에 따라서 import 목록을 구분
        * `datasource-*.yml` - DataSource 설정
        * `environment-*.yml` - 환경 설정

---

### Package

기본 패키지는 `com.example.api` 입니다. 기능(도메인)별 패키지 아래에 계층을 둡니다.

* **Controller** 는 `com.example.api.*.controller` 하위에 작성. Swagger 문서는 같은 패키지의 `XXXControllerDocs` 인터페이스에 작성
* **Service** 는 `com.example.api.*.service` 하위에 작성
* **Dto** 는 `com.example.api.*.dto` 하위에 작성. 기능별 `XXXDto` 한 파일 안에 요청·응답을 중첩 클래스로 둠
* **Entity** 는 `com.example.api.domain.entity` 하위에 작성. 클래스 이름에 `Entity` 접미사를 붙이지 않음 (`Member`, `Todo`)
* **Entity Repository** 는 `com.example.api.domain.repository` 하위에 작성
  → `JpaRepository` 로 기본적인 CRUD 를 처리하는 경우
* **Custom Repository** 는 `com.example.api.*.repository` 하위에 작성
  → **QueryDSL** 처럼 조건이 많거나 동적 SQL 처리가 필요한 경우
* **Mapper** 는 `com.example.api.*.mapper` 하위에 작성, SQL 은 `resources/mapper/*` 하위에 작성
* **공통** 코드는 `com.example.api.common` (응답, 예외, 상태 코드, 컴포넌트), 설정은 `com.example.api.config` 하위에 작성

---

### API

컨텍스트 경로는 `/api` 입니다. 자원 경로는 복수형으로 쓰고, 수정·삭제 대상은 경로의 `{id}` 로 받습니다.

| 메서드 | 경로 | 설명 | 인증 |
|--------|------|------|------|
| POST | `/auth/register` | 회원가입 | 불필요 |
| POST | `/auth/login` | 로그인 (액세스 토큰 발급) | 불필요 |
| GET | `/members`, `/members/paged`, `/members/{id}` | 회원 조회 | 필요 |
| POST | `/members` | 회원 추가 | 필요 |
| PUT | `/members/{id}` | 회원 수정 | 필요 |
| DELETE | `/members/{id}` | 회원 삭제 | 필요 |
| GET | `/todos`, `/todos/paged`, `/todos/{id}` | 할 일 조회 | 불필요 |
| POST | `/todos` | 할 일 추가 | 불필요 |
| PUT | `/todos/{id}` | 할 일 수정 | 불필요 |
| DELETE | `/todos/{id}` | 할 일 삭제 | 불필요 |

요청 예제는 `http/` 디렉터리에 있습니다 (IntelliJ HTTP Client).

---

### Filename Prefix and Suffix

#### Filename suffix

* `XXXController`: 요청값을 검사하고 응답값을 반환하기 위한 클래스
* `XXXService`: 비즈니스 로직을 처리하기 위한 클래스
* `XXXDto`: 파라미터를 전달받기 위한 클래스
* `XXXRepository`: `JpaRepository`를 상속받아 Entity의 기본적인 CRUD(저장, 조회, 수정, 삭제) 작업을 처리하거나, 복잡한 Query 처리를
  위한 메서드를 정의하는 클래스 및 인터페이스
* `XXXControllerDocs`: Swagger 문서를 위한 인터페이스 (`XXXController` 가 구현)
* `XXXSpecification`: JPA Specification 사용하여 다중 조건을 구현하기 위한 클래스
* `XXXMapper`: 저장 프로시저나 SQL문으로 객체를 연결하기 위한 클래스

---

### Method Prefix and Suffix

#### Controller, Service Method Prefix

* `getXXX`: 객체를 반환하는 경우
* `setXXX`: 객체를 설정하는 경우
* `buildXXX`: 객체를 빌더 패턴으로 설정하는 경우
* `insertXXX`: 객체를 저장하는 경우
* `updateXXX`: 객체를 수정하는 경우
* `deleteXXX`: 객체를 삭제하는 경우

#### Mapper, Repository Method Prefix

* `selectXXX`: select 질의문으로 단일행을 조회하는 경우
* `selectXXXs`: select 질의문으로 다중행을 조회하는 경우
* `selectXXXCount`: select 질의문으로 갯수를 조회하는 경우
* `insertXXX`: insert 질의문으로 단일행을 저장하는 경우
* `insertXXXs`: insert 질의문으로 다중행을 저장하는 경우
* `updateXXX`: update 질의문으로 단일행을 수정하는 경우
* `updateXXXs`: update 질의문으로 다중행을 수정하는 경우

---

### Response Format

* 각 `*Controller` 는 성공 응답을 `BaseResponse` 로 반환합니다. 페이징 응답의 `data` 는 `PageResponse` 입니다.
* `ExceptionAdvice` 가 예외를 `ErrorResponse` 로 바꿔 반환합니다.
* 예외는 `throw new ApiException(ApiStatus.TODO_NOT_FOUND)` 처럼 던집니다. HTTP 상태는 `ApiStatus` 에 묶여 있어 던지는 곳에서 지정하지 않습니다.

```json
{"statusCode": "OK", "message": "성공", "data": {"id": 1, "title": "..."}}
```

```json
{"statusCode": "TODO_NOT_FOUND", "message": "존재하지 않는 할 일입니다.", "method": "GET", "path": "/api/todos/0", "timestamp": "20260101000000"}
```

---

### Response Code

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

### Static Analysis Tools

#### Checkstyle

Checkstyle은 코드 스타일 유지를 위한 정적 코드 분석 도구입니다.

* **Version**: 12.3.1
* **Configuration**:
    * `config/checkstyle/google-checkstyle.xml`: Google 스타일 가이드를 따르는 Checkstyle 규칙을 정의한 설정 파일입니다.
    * `config/checkstyle/checkstyle-suppressions.xml`: 특정 경고나 규칙 위반을 억제하기 위한 설정 파일입니다.

#### PMD

PMD는 코드 품질 유지 및 코드 스타일 규칙 적용을 위한 정적 코드 분석 도구입니다.

* **Version**: 7.21.0
* **Configuration**:
    * `config/pmd/custom-ruleset.xml`: PMD 규칙을 정의한 설정 파일입니다.

Checkstyle 과 PMD 설정은 spring-react-boilerplate, spring-webflux-boilerplate 와 같은 파일을 씁니다 (한 줄 최대 120자).

### Test

```bash
./gradlew build                # 컴파일 + Checkstyle + PMD + 단위 테스트
./gradlew test -Pintegration   # 통합 테스트 포함 전체 실행 (Docker 필요)
./gradlew clean test -Pintegration -Pcoverage   # JaCoCo 리포트(build/jacoco/html) + 라인 커버리지 60% 검증
```

* 단위 테스트는 빌드할 때 항상 실행됩니다.
* `@Tag("integration")` 이 붙은 `@SpringBootTest` 테스트는 `-Pintegration` 옵션을 줄 때만 실행됩니다.
* 통합 테스트는 Testcontainers 로 MySQL 과 Redis 컨테이너를 직접 띄웁니다. Docker 만 실행 중이면 되고, 로컬에 DB 나 Redis 를 따로 준비할 필요가 없습니다.
* 스키마와 시드 데이터는 docker compose 와 같은 `docker/init-sample.sql` 을 사용합니다.
* 단언은 AssertJ(`assertThat`)로 쓰고, 테스트 메서드 이름은 `동작_조건` 형식(`getTodo_notFoundId`)으로 짓습니다.
* 새 통합 테스트는 `IntegrationTestSupport` 를 상속하고 `@Tag("integration")` 을 붙입니다.
* GitHub Actions(`.github/workflows/ci.yml`)는 push 와 PR 마다 `./gradlew build -Pintegration` 을 실행합니다.

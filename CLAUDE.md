# springboot-boilerplate

Spring Boot(MVC) 기반 REST API 보일러플레이트.
코드 규칙은 `spring-react-boilerplate`(백엔드), `kotlin-springboot-boilerplate`, `spring-webflux-boilerplate` 와 맞춘다.

- **Java 25** / **Spring Boot 4.2.0** / **Gradle 9.9.3**
- **DB**: MySQL 8.0 - Read/Write 분리
- **ORM/Query**: JPA + QueryDSL 7.7 (OpenFeign fork) + MyBatis 4.1.0
- **캐시 / 인증**: Redis, JWT (JJWT 0.13.0) + Spring Security
- **코드 품질**: Checkstyle 12.3.1 (Google Style) + PMD 7.21.0 + JaCoCo 0.8.14

## 빌드 & 실행

```bash
docker compose up -d                              # MySQL(3306), Redis(6379) 등 공용 인프라
./gradlew bootRun                                 # http://localhost:9091/api (Swagger: /api/swagger-ui.html)
./gradlew build                                   # 컴파일 + Checkstyle + PMD + 단위 테스트
./gradlew build -Pintegration                     # 통합 테스트 포함 (Docker 필요, CI 와 같음)
./gradlew clean test -Pintegration -Pcoverage     # JaCoCo 리포트 + 라인 커버리지 60% 검증
```

JDK 25 가 필요하다. `docker-compose.yml`, `docker/init.sql`, `docker/init-sample.sql` 은 네 보일러플레이트가 같은 내용으로
함께 쓰므로 한쪽만 고치지 않는다.

## 프로파일

`local` (기본) | `dev` | `stg` | `prd`

- `config/datasource/datasource-{profile}.yml` — DataSource
- `config/environment/environment-{profile}.yml` — JWT, Jasypt, Redis, Swagger

## 아키텍처

```
Controller → Service → Repository(QueryDSL) / Mapper(MyBatis) → Database
                     → domain/repository(JPA)
```

기본 패키지는 `com.example.api`.

- `<기능>/controller` — `XXXController` 와 Swagger 문서용 `XXXControllerDocs` 인터페이스
- `<기능>/service`, `<기능>/dto`(`XXXDto` 안에 중첩 클래스), `<기능>/repository`(QueryDSL), `<기능>/mapper`(MyBatis)
- `domain/entity`, `domain/repository` — 엔티티와 `JpaRepository`. 엔티티 이름에 `Entity` 접미사를 붙이지 않는다
- `common` — `response`(BaseResponse, ErrorResponse, PageResponse), `exception`(ApiException), `type`(ApiStatus), `advice`
- `config` — DataSource, Redis, Security(JWT), OpenAPI

## 코드 작성 규칙

- 성공 응답은 `BaseResponse.ok(data)`, 페이징 응답의 data 는 `PageResponse.of(...)`.
- 예외는 `throw new ApiException(ApiStatus.XXX)`. HTTP 상태는 `ApiStatus` 에 정의하고 던지는 곳에서 지정하지 않는다.
- `ApiStatus` 이름이 응답의 `statusCode` 로 나간다. 도메인 접두(`AUTH_`, `MEMBER_`, `TODO_`) 또는
  공통 접두(`VALIDATION_`, `PERMISSION_`, `RESOURCE_`, `SYSTEM_`)를 쓴다. 코드를 추가하면 README 의 표도 고친다.
- URL 은 복수형 자원 경로(`/todos`, `/todos/{id}`). 수정·삭제 대상 id 는 경로로 받는다.
- 엔티티 ↔ DTO 변환은 DTO 의 정적 메서드(`XXXDto.Response.from(entity)`)로 한다. 매핑 라이브러리는 쓰지 않는다.
- 의존성 주입은 `@RequiredArgsConstructor` 생성자 주입, 로그는 `@Slf4j`.
- 모든 클래스와 public 메서드에 한글 Javadoc 을 쓴다.
- 한 줄 최대 120자, import 는 static 먼저 그다음 알파벳순 (Checkstyle 이 검사).

## 테스트

- 단언은 AssertJ `assertThat`. 메서드 이름은 `동작_조건`(`getTodo_notFoundId`), `@DisplayName` 은 한글.
- `@SpringBootTest` 테스트는 `IntegrationTestSupport` 를 상속하고 `@Tag("integration")` 을 붙인다.
  Testcontainers 가 MySQL, Redis 를 띄우며 스키마와 시드는 `docker/init-sample.sql` 을 쓴다.

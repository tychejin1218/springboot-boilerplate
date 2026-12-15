---
paths:
  - "build.gradle"
  - "src/main/resources/**/*.yml"
  - "src/main/java/**/config/**/*.java"
---
# 설정 & 인프라

## 프로파일 구조

```
src/main/resources/
├── application.yml                    # 메인 설정 (서버, 프로파일 그룹)
├── config/
│   ├── datasource/
│   │   ├── datasource-local.yml       # 로컬 DB/Redis 설정
│   │   ├── datasource-dev.yml
│   │   ├── datasource-stg.yml
│   │   └── datasource-prd.yml
│   └── environment/
│       ├── environment-local.yml      # 로컬 환경 설정 (Jasypt, JWT, Swagger)
│       ├── environment-dev.yml
│       ├── environment-stg.yml
│       └── environment-prd.yml
├── logback-spring.xml                 # 로깅 설정
└── mapper/                            # MyBatis XML 매퍼
    └── member/MemberMapper.xml
```

### 프로파일 그룹

`application.yml` 의 `spring.profiles.group` 이 프로파일마다 설정 파일, 로깅, DataSource 구성을 묶는다.

| 프로파일 | 설정 파일 | 로깅 | DataSource |
|----------|----------|------|-----------|
| local | datasource-local.yml + environment-local.yml | console, local level | `main_db_single` |
| dev | datasource-dev.yml + environment-dev.yml | console, dev level | `main_db_replication` |
| stg | datasource-stg.yml + environment-stg.yml | file, stg level | `main_db_replication` |
| prd | datasource-prd.yml + environment-prd.yml | file, prd level | `main_db_replication` |

기본 활성 프로파일: `local`

## DataSource 설정

`MainDataSourceConfig.java` 가 프로파일에 따라 단일 또는 Read/Write 분리 구조로 구성한다.

- `main_db_single` (local): `main.datasource.single.*` 로 `mainDataSource` 하나만 만든다
- `main_db_replication` (dev/stg/prd):
  - `mainWriterDataSource`: 쓰기용 (prefix: `main.datasource.writer`)
  - `mainReaderDataSource`: 읽기 전용 (prefix: `main.datasource.reader`)
  - `mainDataSource`: `LazyConnectionDataSourceProxy`로 자동 라우팅

같은 클래스가 JPA(`mainEntityManagerFactory`, `mainTransactionManager`), MyBatis(`mainSessionFactory`), QueryDSL(`mainJpaQueryFactory`) 빈도 등록한다.
스캔 대상은 `com.example.api.**.entity`, `**.repository`, `**.mapper` 이고, MyBatis XML 은 `classpath:mapper/**/*.xml` 이다.

**DB**: MySQL 8.0 (로컬은 Docker MySQL 의 `sample` DB)
**드라이버**: `com.mysql.cj.jdbc.Driver` (mysql-connector-j)
**커넥션 풀**: HikariCP (local 기준 max: 5, min idle: 2)

```yaml
# datasource-local.yml
main:
  datasource:
    single:
      driver-class-name: com.mysql.cj.jdbc.Driver
      jdbc-url: jdbc:mysql://localhost:3306/sample?serverTimezone=UTC&characterEncoding=UTF-8
      username: sample
      password: ENC(...)
      maximum-pool-size: 5
      minimum-idle: 2
  jpa:
    generate-ddl: false
    show-sql: false
    database-platform: org.hibernate.dialect.MySQLDialect
    properties:
      hibernate:
        show_sql: true
        format_sql: true
        use_sql_comments: true

# datasource-dev.yml / stg / prd 는 single 대신 writer, reader 를 둔다
main:
  datasource:
    writer:
      jdbc-url: ...
    reader:
      jdbc-url: ...
```

## Redis 설정

`RedisConfig.java` 하나에서 프로파일별 연결 팩토리를 만든다. 접속 정보는 `datasource-{profile}.yml` 에 있다.

- `@Profile("local")` - 단일 노드 (Standalone)
- `@Profile("!local")` - 클러스터 (topology refresh 60초, `REPLICA_PREFERRED` 읽기)
- 템플릿 빈: `stringRedisTemplate`, `objectRedisTemplate`(JSON 직렬화), `integerRedisTemplate`

```yaml
# local (Standalone)
redis:
  stand-alone:
    host: localhost
    port: 6379
    timeout: 3000

# dev/stg/prd (Cluster)
redis:
  cluster:
    nodes:
      127.0.0.1:7001
```

- Lettuce 클라이언트
- `RedisComponent`(`common/component`)로 문자열·객체·정수 저장/조회(`setStringValue`/`getStringValue`, `setObjectValue`/`getObjectValue`, `setIntegerValue`/`getIntegerValue`), 삭제(`deleteKey`), 캐시 조회(`getCacheOrDefault`) 처리
- `RedisComponent` 는 Redis 오류를 로그만 남기고 삼킨다. `getCacheOrDefault` 는 캐시를 못 읽으면 공급자(DB 조회)로 넘어간다

### Redis 키 규칙

- 캐시 키는 `Constants.BP_CACHE_PREFIX`(`BP:`) 로 시작한다
- 단건: `BP:todo:{id}`, 목록: `BP:todos:list` (`TodoController`, `MemberController` 의 `CACHE_PREFIX`, `LIST_CACHE_KEY` 상수)
- 수정·삭제 시 단건 키와 목록 키를 함께 지운다 (`evictCache`)

## 설정 암호화 (Jasypt)

- `JasyptConfig` 에서 `jasyptStringEncryptor` 빈 등록 (PBEWITHHMACSHA512ANDAES_256, RandomSalt/RandomIv, base64)
- 프로퍼티에서 `ENC(암호화된값)` 형태로 사용
- 비밀번호: `jasypt.encryptor.password` (`JASYPT_ENCRYPTOR_PASSWORD` 환경변수로 주입. local 만 기본값이 있고, 값이 없으면 기동 실패)
- 암호문은 `jasyptStringEncryptor` 빈의 `encrypt(...)` 로 만든다 (`JasyptConfigurationTest` 참고). 암호문 생성용 Gradle 태스크는 없다

## 인증 (JWT + Spring Security)

- `config/security/SecurityConfig` 에서 경로별 권한을 정한다. 목록에 없는 경로는 `anyRequest().authenticated()` 로 인증이 필요하다
- 인증 없이 열려 있는 경로: `/auth/login`, `/auth/register`, `/auth/token/refresh`, `/actuator/health/**`, `/actuator/info`, Swagger(`/api-docs/**`, `/swagger-ui/**`, `/swagger-ui.html`)
- `JwtAuthenticationFilter` 가 `Authorization: Bearer {accessToken}` 헤더를 검증한다
- 토큰은 `type` 클레임(access/refresh)으로 구분한다. 리프레시 토큰은 회원별로 Redis(`BP:auth:refresh:{memberId}`)에 하나만 두고, 재발급 때 교체하고 로그아웃 때 지운다
- 유효 기간: `jwt.access-token-validity`(5m), `jwt.refresh-token-validity`(14d)
- 서명 키: `jwt.secret-key` (`JWT_SECRET` 환경변수로 주입. local 만 더미 기본값)
- 필수 환경변수 목록은 `.env.example` 에 둔다

## 정적 분석 도구

### Checkstyle

- 버전: 12.3.1 (`build.gradle`의 `checkstyle.toolVersion`)
- 설정: `config/checkstyle/google-checkstyle.xml` (Google Java Style, 2-space 들여쓰기, 한 줄 최대 120자)
- 억제: `config/checkstyle/checkstyle-suppressions.xml`
- `ignoreFailures = false`, `maxWarnings = 0`
- 리포트: `build/checkstyle-output/checkstyle-report.xml`

### PMD

- 버전: 7.21.0
- 설정: `config/pmd/custom-ruleset.xml`
- `ignoreFailures = false`
- 리포트: `build/pmd-output/pmd-report.xml`

### JaCoCo

- 버전: 0.8.14
- `-Pcoverage` 를 주면 리포트 생성과 최소 라인 커버리지(0.60) 검증이 추가된다
- 리포트 경로와 측정 제외 대상은 [testing.md](testing.md) 의 "JaCoCo 커버리지"

```bash
./gradlew checkstyleMain                         # Checkstyle 실행
./gradlew pmdMain                                # PMD 실행
./gradlew checkstyleMain pmdMain                 # 전체 정적 분석
./gradlew clean test -Pintegration -Pcoverage    # 테스트 + 커버리지 리포트
```

## 빌드 설정 참고

- QueryDSL: OpenFeign 포크 `io.github.openfeign.querydsl` 7.7 (패키지명은 `com.querydsl.*` 그대로)
- QueryDSL Q클래스는 `./gradlew compileJava` 때 `build/generated/sources/annotationProcessor/java/main/` 에 생성된다
- 빌드 산출물: `build/libs/app.jar`
- Maven Repository: `mavenCentral()`
- 설정 파일(`config/checkstyle/`, `config/pmd/`)과 `docker-compose.yml`, `docker/*.sql` 은 다른 보일러플레이트와 같은 내용을 쓰므로 한쪽만 고치지 않는다

## Swagger (SpringDoc OpenAPI)

의존성 버전, 프로파일별 활성화(local/dev/stg 켜짐, prd 꺼짐), `OpenApiConfig` 구조는 [openapi.md](openapi.md) 를 본다.

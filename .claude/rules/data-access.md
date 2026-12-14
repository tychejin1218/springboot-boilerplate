---
paths:
  - "src/main/java/**/repository/**/*.java"
  - "src/main/java/**/mapper/**/*.java"
  - "src/main/resources/mapper/**/*.xml"
---
# 데이터 접근 계층

## 3중 쿼리 메커니즘

이 프로젝트는 **JPA Query Method**, **QueryDSL**, **MyBatis** 3가지 쿼리 방식을 동시 지원.

### 1. JPA Query Method (Spring Data JPA)

**위치**: `domain/repository/` 패키지

```java
// domain/repository/MemberRepository.java
public interface MemberRepository extends
    JpaRepository<Member, Long>,
    JpaSpecificationExecutor<Member> {

  Optional<Member> findByEmail(String email);

  List<Member> findAllByNameContainingIgnoreCaseAndEmailContainingIgnoreCase(
      String name, String email, Sort sort);
}
```

- 간단한 CRUD 및 조건 조회에 적합
- `JpaRepository<Entity, ID>` 상속
- 저장·수정·삭제와 PK 단건 조회는 JPA Repository 로 한다 (`save`, `findById`, `delete`)
- `Specification` 예제는 `domain/repository/MemberSpecification.java`

### 2. QueryDSL

**위치**: 각 패키지의 `repository/` 패키지. 클래스 이름은 `XXXQueryRepository` (JPA 의 `XXXRepository` 와 구분)

```java
// todo/repository/TodoQueryRepository.java
@Slf4j
@RequiredArgsConstructor
@Repository
public class TodoQueryRepository {

  private final JPAQueryFactory jpaQueryFactory;

  public List<TodoDto.Response> selectTodoList(TodoDto.Request todoRequest) {

    QTodo todoEntity = QTodo.todo;
    QMember memberEntity = QMember.member;

    // 동적 조회 조건 생성
    BooleanBuilder builder = new BooleanBuilder();
    if (StringUtils.hasText(todoRequest.getTitle())) {
      builder.and(todoEntity.title.contains(todoRequest.getTitle()));
    }
    if (todoRequest.getCompleted() != null) {
      builder.and(todoEntity.completed.eq(todoRequest.getCompleted()));
    }

    List<Tuple> tuples = jpaQueryFactory
        .select(todoEntity, memberEntity)
        .from(todoEntity)
        .leftJoin(memberEntity)
        .on(todoEntity.memberId.eq(memberEntity.id))
        .where(builder)
        .orderBy(todoEntity.id.desc())
        .setHint(Constants.HIBERNATE_SQL_COMMENT, "TodoQueryRepository.selectTodoList")
        .fetch();

    // Entity -> DTO 변환
    return toResponseList(tuples, todoEntity, memberEntity);
  }
}
```

- 동적 쿼리, 복잡한 조건에 적합
- `BooleanBuilder`로 동적 WHERE 조건 조합
- Entity 로 조회한 뒤 `XXXDto.Response.from(entity)` 로 DTO 변환
- `setHint(Constants.HIBERNATE_SQL_COMMENT, "클래스.메서드")`로 SQL 코멘트 추적
- Entity 사이에 연관관계 매핑이 없으므로 조인은 `leftJoin(...).on(todo.memberId.eq(member.id))` 처럼 id 로 한다

#### 페이징

`selectPagedTodoList` 를 따른다.

- 요청 DTO 는 `PageDto` 를 상속한 `XXXDto.PageRequest`. `pageRequest.pageRequest()` 로 Spring `PageRequest` 를 얻어 `offset`/`limit` 에 쓴다
- 건수 조회 쿼리를 따로 실행하고 `PageableExecutionUtils.getPage(목록, pageRequest.pageRequest(), () -> totalCount)` 로 `Page` 를 만든다
- 정렬은 허용한 필드만 `switch` 로 `OrderSpecifier` 에 매핑하고, 그 밖의 필드는 `ApiException(ApiStatus.VALIDATION_METHOD_ARGUMENT_INVALID)`. 정렬 조건이 없으면 `id desc`

### 3. MyBatis

**위치**: 인터페이스 - `{패키지}/mapper/`, XML - `resources/mapper/{패키지명}/`

```java
// member/mapper/MemberMapper.java
@Mapper
@Repository
public interface MemberMapper {
  List<SampleDto.MemberResponse> selectMembers(SampleDto.MemberRequest memberRequest);
}
```

```xml
<!-- resources/mapper/member/MemberMapper.xml -->
<mapper namespace="com.example.api.member.mapper.MemberMapper">

  <select id="selectMembers" parameterType="MemberRequest" resultType="MemberResponse">
    select *
    from member
    <where>
      <if test="email != null and email != ''">
        and email like concat('%', #{email}, '%')
      </if>
    </where>
    order by id desc
  </select>

</mapper>
```

- 복잡한 네이티브 SQL 제어에 적합
- DTO에 `@Alias` 어노테이션으로 타입 별칭 등록 (`member/dto/SampleDto.java` 의 `@Alias("MemberRequest")`)
- `MainDataSourceConfig` 가 `com.example.api` 아래의 `@Alias` 클래스를 모두 스캔해 등록하므로 별칭은 프로젝트 전체에서 겹치지 않게 짓는다
- `<mapper namespace>` 는 Mapper 인터페이스의 FQCN
- 생성된 PK 가 필요하면 `useGeneratedKeys="true" keyProperty="id"`

## Read/Write DataSource 분리

`main_db_replication` 프로파일(dev/stg/prd)에서는 `LazyConnectionDataSourceProxy`를 사용하여 트랜잭션 종류에 따라 자동 라우팅한다. local(`main_db_single`)은 DataSource 가 하나다.

```java
// 읽기 전용 → Reader DataSource로 라우팅
@Transactional(readOnly = true)
public List<TodoDto.Response> getTodoList(TodoDto.Request todoRequest) { ... }

// 쓰기 → Writer DataSource로 라우팅
@Transactional
public TodoDto.Response insertTodo(TodoDto.InsertRequest insertTodoRequest) { ... }
```

설정 구조(`datasource-{profile}.yml`)는 [configuration.md](configuration.md) 의 "DataSource 설정" 을 본다.

## Entity 작성 규칙

```java
/**
 * 할 일 엔티티
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@DynamicUpdate
@Entity
@Table(name = "todo")
public class Todo {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "member_id")
  private Long memberId;

  private String title;

  private String description;

  private Boolean completed;
}
```

- 클래스 이름에 `Entity` 접미사를 붙이지 않는다 (`Member`, `Todo`)
- PK 는 `@Id` + `@GeneratedValue(strategy = GenerationType.IDENTITY)`
- `@Column(name = ...)` 은 컬럼명이 필드명과 다를 때 쓴다 (`member_id`)
- 다른 테이블은 연관관계 매핑 없이 id 필드(`memberId`)로 참조한다
- 수정은 Service 에서 값이 있는 필드만 setter 로 바꾼 뒤 `repository.save(entity)` (`TodoService.updateTodo`)
- 테이블·컬럼 이름은 [db-conventions.md](db-conventions.md)

## 트랜잭션 규칙

- 조회: `@Transactional(readOnly = true)` 필수 (Reader DB 라우팅)
- 변경: `@Transactional` 필수 (Writer DB 라우팅)
- 트랜잭션 어노테이션은 Service 메서드에 붙인다

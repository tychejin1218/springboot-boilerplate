---
paths:
  - "src/main/java/**/entity/**/*.java"
  - "**/*.sql"
---
# DB 네이밍 컨벤션

이 프로젝트의 스키마와 시드 데이터는 `docker/init-sample.sql` 하나에 있다 (`sample` DB 의 `member`, `todo`).
아래는 그 파일이 따르는 규칙이다.

> `docker/init-sample.sql`, `docker/init.sql`, `docker-compose.yml` 은 네 보일러플레이트 저장소가 같은 내용으로 함께 쓴다. 한쪽만 고치지 않는다.
> 이 프로젝트가 쓰는 것은 `init-sample.sql` 뿐이다 (`init.sql` 의 `boilerplate_db` 는 다른 보일러플레이트용).

---

## 1. Database Schema Name

- 소문자로 작성

```
예시: sample
```

---

## 2. Table Name

- 소문자 + 언더스코어, 단수형
- Entity 클래스 이름과 맞춘다 (`member` ↔ `Member`, `todo` ↔ `Todo`)

---

## 3. Column Name

- 소문자 + 언더스코어 (`member_id`)
- PK 는 `id`, 다른 테이블을 참조하는 컬럼은 `<참조 테이블명>_id`
- PK 를 맨 앞에 둔다

---

## 4. FK (Foreign Key) Name

- 형식: `fk_<테이블명>_<참조 테이블명>`

```sql
CONSTRAINT fk_todo_member
    FOREIGN KEY(member_id)
        REFERENCES sample.member(id)
        ON DELETE SET NULL
```

---

## 5. DDL 작성 형식

```sql
DROP TABLE IF EXISTS sample.todo;

CREATE TABLE sample.todo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '할 일 ID (자동 증가값)',
    member_id BIGINT COMMENT '회원 ID (할 일을 추가한 회원)',
    title VARCHAR(255) COMMENT '할 일 제목',
    description TEXT COMMENT '할 일 내용',
    completed BOOLEAN DEFAULT 0 NOT NULL COMMENT '할 일 완료 여부 (true: 완료, false: 미완료)',
    CONSTRAINT fk_todo_member
        FOREIGN KEY(member_id)
            REFERENCES sample.member(id)
            ON DELETE SET NULL
) COMMENT='회원의 할 일 정보 테이블';
```

### 작성 규칙 요약

| 항목 | 규칙 |
|------|------|
| DROP | `DROP TABLE IF EXISTS` 선행 (FK 의존 순서의 역순) |
| 스키마 | 테이블 이름 앞에 `sample.` 을 붙인다 |
| PK | `BIGINT PRIMARY KEY AUTO_INCREMENT` 인라인 |
| 유일값 | 컬럼에 `UNIQUE` 인라인 (`email VARCHAR(50) UNIQUE`) |
| 코멘트 | 모든 컬럼과 테이블에 한국어 COMMENT |

---

## 6. 스키마 변경 시

- JPA 가 스키마를 만들지 않는다 (`main.jpa.generate-ddl: false`). 테이블·컬럼을 바꾸면 `docker/init-sample.sql` 과 Entity 를 함께 고친다
- 통합 테스트(Testcontainers)도 같은 파일로 DB 를 만든다. 시드 데이터(회원 3명과 할 일)에 기대는 테스트가 있으므로 시드를 바꾸면 테스트도 확인한다
- 로컬 Docker DB 에 반영하려면 볼륨을 지우고 다시 띄운다: `docker compose down -v && docker compose up -d`

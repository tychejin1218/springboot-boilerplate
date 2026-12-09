package com.example.boilerplate.support;

import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * 통합 테스트 공통 지원 클래스
 *
 * <p>Testcontainers 로 MySQL 과 Redis 를 한 번만 띄우고,
 * 접속 정보를 {@code main.datasource.*}, {@code redis.stand-alone.*} 프로퍼티에 연결한다.
 * 컨테이너는 JVM 종료 시 Testcontainers 가 정리한다.
 *
 * <p>MySQL 스키마와 시드 데이터는 docker compose 와 같은 {@code docker/init-sample.sql} 을 사용한다.
 */
@SuppressWarnings({"PMD.AbstractClassWithoutAbstractMethod", "resource"})
public abstract class IntegrationTestSupport {

  private static final int MYSQL_PORT = 3306;
  private static final int REDIS_PORT = 6379;
  private static final String JDBC_URL_FORMAT =
      "jdbc:mysql://%s:%d/sample?serverTimezone=UTC&characterEncoding=UTF-8";

  private static final GenericContainer<?> MYSQL = new GenericContainer<>("mysql:8.0")
      .withEnv("MYSQL_ROOT_PASSWORD", "root")
      // 초기화 스크립트의 한글이 깨지지 않도록 클라이언트 문자셋과 무관하게 서버 문자셋(utf8mb4)을 사용
      .withCommand(
          "--character-set-server=utf8mb4",
          "--collation-server=utf8mb4_unicode_ci",
          "--skip-character-set-client-handshake")
      .withCopyFileToContainer(
          MountableFile.forHostPath("docker/init-sample.sql"),
          "/docker-entrypoint-initdb.d/02-sample.sql")
      .withExposedPorts(MYSQL_PORT)
      // 초기화용 임시 서버(port: 0)가 아닌 실제 서버가 뜰 때까지 대기
      .waitingFor(Wait.forLogMessage(".*mysqld: ready for connections.*port: 3306\\s.*", 1));

  private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.0")
      .withExposedPorts(REDIS_PORT);

  static {
    MYSQL.start();
    REDIS.start();
  }

  /**
   * 컨테이너 접속 정보를 스프링 프로퍼티에 연결
   *
   * @param registry 동적 프로퍼티 레지스트리
   */
  @DynamicPropertySource
  static void registerProperties(DynamicPropertyRegistry registry) {
    String jdbcUrl = String.format(
        JDBC_URL_FORMAT, MYSQL.getHost(), MYSQL.getMappedPort(MYSQL_PORT));
    registry.add("main.datasource.single.jdbc-url", () -> jdbcUrl);
    registry.add("main.datasource.writer.jdbc-url", () -> jdbcUrl);
    registry.add("main.datasource.reader.jdbc-url", () -> jdbcUrl);
    registry.add("redis.stand-alone.host", REDIS::getHost);
    registry.add("redis.stand-alone.port", () -> REDIS.getMappedPort(REDIS_PORT));
  }
}

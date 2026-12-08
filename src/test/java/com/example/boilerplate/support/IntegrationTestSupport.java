package com.example.boilerplate.support;

import java.io.IOException;
import java.net.InetAddress;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.Container;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.utility.MountableFile;

/**
 * 통합 테스트 공통 지원 클래스
 *
 * <p>Testcontainers 로 MySQL 과 Redis 클러스터(단일 노드)를 한 번만 띄우고,
 * 접속 정보를 {@code main.datasource.*}, {@code redis.cluster.nodes} 프로퍼티에 연결한다.
 * 컨테이너는 JVM 종료 시 Testcontainers 가 정리한다.
 *
 * <p>MySQL 스키마와 시드 데이터는 {@code script/sample/schema.sql}, {@code data.sql} 을 그대로 사용한다.
 */
@SuppressWarnings({"PMD.AbstractClassWithoutAbstractMethod", "PMD.DoNotUseThreads", "resource"})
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
          MountableFile.forClasspathResource("script/sample/schema.sql"),
          "/docker-entrypoint-initdb.d/1-schema.sql")
      .withCopyFileToContainer(
          MountableFile.forClasspathResource("script/sample/data.sql"),
          "/docker-entrypoint-initdb.d/2-data.sql")
      .withExposedPorts(MYSQL_PORT)
      // 초기화용 임시 서버(port: 0)가 아닌 실제 서버가 뜰 때까지 대기
      .waitingFor(Wait.forLogMessage(".*mysqld: ready for connections.*port: 3306\\s.*", 1));

  private static final GenericContainer<?> REDIS = new GenericContainer<>("redis:7.0")
      .withCommand("redis-server", "--cluster-enabled", "yes")
      .withExposedPorts(REDIS_PORT);

  static {
    MYSQL.start();
    REDIS.start();
    initRedisCluster();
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
    registry.add("redis.cluster.nodes", IntegrationTestSupport::redisNode);
  }

  /**
   * 단일 노드 Redis 를 클러스터로 구성
   *
   * <p>클러스터 클라이언트는 노드가 알려 주는 주소로 다시 접속하므로,
   * 호스트에서 접근 가능한 주소(매핑 포트)를 알리도록 설정한 뒤 전체 슬롯을 할당한다.
   */
  private static void initRedisCluster() {
    try {
      String host = InetAddress.getByName(REDIS.getHost()).getHostAddress();
      String port = String.valueOf(REDIS.getMappedPort(REDIS_PORT));
      redisCli("config", "set", "cluster-announce-ip", host);
      redisCli("config", "set", "cluster-announce-port", port);
      redisCli("cluster", "addslotsrange", "0", "16383");
    } catch (IOException e) {
      throw new IllegalStateException("Redis 클러스터 초기화 실패", e);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new IllegalStateException("Redis 클러스터 초기화 중단", e);
    }
  }

  private static void redisCli(String... args) throws IOException, InterruptedException {
    String[] command = new String[args.length + 1];
    command[0] = "redis-cli";
    System.arraycopy(args, 0, command, 1, args.length);
    Container.ExecResult result = REDIS.execInContainer(command);
    if (result.getExitCode() != 0 || result.getStdout().contains("ERR")) {
      throw new IllegalStateException(
          "redis-cli 실패: " + result.getStdout() + result.getStderr());
    }
  }

  private static String redisNode() {
    return REDIS.getHost() + ":" + REDIS.getMappedPort(REDIS_PORT);
  }
}

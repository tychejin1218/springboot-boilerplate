package com.example.boilerplate.config;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import com.example.boilerplate.support.IntegrationTestSupport;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.datasource.LazyConnectionDataSourceProxy;
import org.springframework.test.context.ActiveProfiles;

@Slf4j
@ActiveProfiles("dev")
@Tag("integration")
// dev 프로파일은 시크릿 기본값이 없으므로 테스트용 값을 직접 넣는다 (Jasypt 키는 local 기본값과 동일)
@SpringBootTest(properties = {
    "jwt.secret-key=test-only-dummy-key-do-not-use-in-any-deployed-env-00000",
    "jasypt.encryptor.password="
        + "gYnK0KZ/3UonUIRzdEHIWiy87fie0dZcIUrDH1KNK1zq24Dg2K18FftH/m1TCVoC"
})
class MainDataSourceReplicationConfigTest extends IntegrationTestSupport {

  @Value("${main.datasource.writer.driver-class-name}")
  String writerDriverClassName;

  @Value("${main.datasource.writer.jdbc-url}")
  String writerJdbcUrl;

  @Value("${main.datasource.writer.username}")
  String writerUsername;

  @Value("${main.datasource.writer.password}")
  String writerPassword;

  @Value("${main.datasource.reader.driver-class-name}")
  String readerDriverClassName;

  @Value("${main.datasource.reader.jdbc-url}")
  String readerJdbcUrl;

  @Value("${main.datasource.reader.username}")
  String readerUsername;

  @Value("${main.datasource.reader.password}")
  String readerPassword;

  @DisplayName("Writer DataSource 설정 테스트")
  @Test
  void testWriterDataSource(
      @Qualifier(MainDataSourceConfig.DATASOURCE_PREFIX
          + "WriterDataSource") DataSource writerDataSource) {

    // Given & When
    // 컨텍스트가 테스트 메서드 간에 공유되므로 커넥션 풀을 닫지 않는다
    HikariDataSource hikariDataSource = (HikariDataSource) writerDataSource;

    // Then
    log.debug("writer hikariDataSource : [{}]", hikariDataSource);
    assertAll(
        () -> assertEquals(writerDriverClassName, hikariDataSource.getDriverClassName()),
        () -> assertEquals(writerJdbcUrl, hikariDataSource.getJdbcUrl()),
        () -> assertEquals(writerUsername, hikariDataSource.getUsername()),
        () -> assertEquals(writerPassword, hikariDataSource.getPassword())
    );
  }

  @DisplayName("Reader DataSource 설정 테스트")
  @Test
  void testReaderDataSource(
      @Qualifier(MainDataSourceConfig.DATASOURCE_PREFIX
          + "ReaderDataSource") DataSource readerDataSource) {

    // Given & When
    // 컨텍스트가 테스트 메서드 간에 공유되므로 커넥션 풀을 닫지 않는다
    HikariDataSource hikariDataSource = (HikariDataSource) readerDataSource;

    // Then
    log.debug("reader hikariDataSource : [{}]", hikariDataSource);
    assertAll(
        () -> assertEquals(readerDriverClassName, hikariDataSource.getDriverClassName()),
        () -> assertEquals(readerJdbcUrl, hikariDataSource.getJdbcUrl()),
        () -> assertEquals(readerUsername, hikariDataSource.getUsername()),
        () -> assertEquals(readerPassword, hikariDataSource.getPassword())
    );
  }

  @DisplayName("Routing DataSource 설정 테스트")
  @Test
  void testRoutingDataSource(
      @Qualifier(MainDataSourceConfig.DATASOURCE_PREFIX
          + MainDataSourceConfig.DATASOURCE_BEAN_NAME) DataSource dataSource) {

    // Given
    assertInstanceOf(LazyConnectionDataSourceProxy.class, dataSource);

    // When
    LazyConnectionDataSourceProxy proxy = (LazyConnectionDataSourceProxy) dataSource;
    DataSource targetDataSource = proxy.getTargetDataSource();

    // Then
    // 기본 대상은 Writer, readOnly 트랜잭션은 Reader 로 라우팅된다
    assertInstanceOf(HikariDataSource.class, targetDataSource);
  }
}

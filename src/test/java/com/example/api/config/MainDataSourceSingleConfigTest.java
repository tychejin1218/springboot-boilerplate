package com.example.api.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.example.api.support.IntegrationTestSupport;
import com.zaxxer.hikari.HikariDataSource;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@Slf4j
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class MainDataSourceSingleConfigTest extends IntegrationTestSupport {

  @Value("${main.datasource.single.driver-class-name}")
  String driverClassName;

  @Value("${main.datasource.single.jdbc-url}")
  String jdbcUrl;

  @Value("${main.datasource.single.username}")
  String username;

  @DisplayName("MainDataSource 설정 테스트")
  @Test
  void mainDataSource(
      @Qualifier(MainDataSourceConfig.DATASOURCE_PREFIX
          + MainDataSourceConfig.DATASOURCE_BEAN_NAME) DataSource dataSource) {

    // Given & When
    // 컨텍스트가 다른 테스트와 공유되므로 커넥션 풀을 닫지 않는다
    HikariDataSource hikariDataSource = (HikariDataSource) dataSource;

    // Then
    log.debug("hikariDataSource : [{}]", hikariDataSource);
    assertAll(
        () -> assertThat(hikariDataSource.getDriverClassName()).isEqualTo(driverClassName),
        () -> assertThat(hikariDataSource.getJdbcUrl()).isEqualTo(jdbcUrl),
        () -> assertThat(hikariDataSource.getUsername()).isEqualTo(username)
    );
  }
}

package com.example.api.config;

import jakarta.annotation.Resource;
import org.jasypt.encryption.StringEncryptor;
import org.jasypt.encryption.pbe.PooledPBEStringEncryptor;
import org.jasypt.encryption.pbe.config.SimpleStringPBEConfig;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Jasypt 설정 ({@code ENC(...)} 속성값 복호화)
 */
@Configuration
public class JasyptConfig {

  private static final String PASSWORD_PROPERTY = "jasypt.encryptor.password";
  private static final String MISSING_PASSWORD_MESSAGE =
      "Jasypt 마스터 키가 설정되지 않았습니다. 환경변수 JASYPT_ENCRYPTOR_PASSWORD 를 주입하세요 "
          + "(프로퍼티: " + PASSWORD_PROPERTY + ").";

  @Resource
  private Environment environment;

  @Bean
  public StringEncryptor jasyptStringEncryptor() {
    String password = resolvePassword();

    SimpleStringPBEConfig config = new SimpleStringPBEConfig();
    config.setPassword(password);
    config.setAlgorithm("PBEWITHHMACSHA512ANDAES_256");
    config.setKeyObtentionIterations("10000");
    config.setPoolSize("1");
    config.setProviderName("SunJCE");
    config.setSaltGeneratorClassName("org.jasypt.salt.RandomSaltGenerator");
    config.setIvGeneratorClassName("org.jasypt.iv.RandomIvGenerator");
    config.setStringOutputType("base64");

    PooledPBEStringEncryptor encryptor = new PooledPBEStringEncryptor();
    encryptor.setConfig(config);

    return encryptor;
  }

  /**
   * Jasypt 마스터 키를 조회한다. 값이 없거나 비어 있으면 기동을 중단한다.
   *
   * @return Jasypt 마스터 키
   */
  private String resolvePassword() {
    String password;
    try {
      password = environment.getProperty(PASSWORD_PROPERTY);
    } catch (IllegalArgumentException e) {
      // ${JASYPT_ENCRYPTOR_PASSWORD} 처럼 기본값 없는 플레이스홀더를 해석하지 못한 경우
      throw new IllegalStateException(MISSING_PASSWORD_MESSAGE, e);
    }
    if (password == null || password.isBlank()) {
      throw new IllegalStateException(MISSING_PASSWORD_MESSAGE);
    }
    return password;
  }
}

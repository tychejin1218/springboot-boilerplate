package com.example.api.common.component;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertAll;

import com.example.api.support.IntegrationTestSupport;
import java.util.concurrent.TimeUnit;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.core.type.TypeReference;

@Slf4j
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
@Tag("integration")
@SpringBootTest
class RedisComponentTest extends IntegrationTestSupport {

  @Autowired
  RedisComponent redisComponent;

  @Order(1)
  @DisplayName("문자열을 저장하고 조회")
  @Test
  void stringSetAndGet() {

    // Given
    String key = "SAMPLE:STR_100";
    String strRequest = "Hello, Redis!";
    long duration = 10L;
    TimeUnit timeUnit = TimeUnit.MINUTES;

    // When
    redisComponent.setStringValue(key, strRequest, duration, timeUnit);

    // Then
    String retrievedValue = redisComponent.getStringValue(key);
    log.debug("retrievedValue : {}", retrievedValue);

    assertAll(
        () -> assertThat(retrievedValue).isNotNull(),
        () -> assertThat(retrievedValue).isEqualTo(strRequest)
    );
  }

  @Order(2)
  @DisplayName("객체를 JSON 문자열 형태로 저장하고 조회")
  @Test
  void objectSetAndGet() {

    // Given
    String key = "SAMPLE:OBJECT_100";
    SampleDto sample = SampleDto.of("100", "Gildong", 30);
    long duration = 10L;
    TimeUnit timeUnit = TimeUnit.MINUTES;

    // When
    redisComponent.setObjectValue(key, sample, duration, timeUnit);

    // Then
    SampleDto retrievedSample = redisComponent.getObjectValue(key, new TypeReference<>() {
    });
    log.debug("retrievedSample : {}", retrievedSample);

    assertAll(
        () -> assertThat(retrievedSample).isNotNull(),
        () -> assertThat(retrievedSample.getId()).isEqualTo(sample.getId()),
        () -> assertThat(retrievedSample.getName()).isEqualTo(sample.getName()),
        () -> assertThat(retrievedSample.getAge()).isEqualTo(sample.getAge())
    );
  }

  @Order(3)
  @DisplayName("정수를 저장하고 조회")
  @Test
  void integerSetAndGet() {

    // Given
    String key = "SAMPLE:INT_100";
    Integer intRequest = 12_345;
    long duration = 10L;
    TimeUnit timeUnit = TimeUnit.MINUTES;

    // When
    redisComponent.setIntegerValue(key, intRequest, duration, timeUnit);

    // Then
    Integer retrievedValue = redisComponent.getIntegerValue(key);
    log.debug("retrievedValue : {}", retrievedValue);

    assertAll(
        () -> assertThat(retrievedValue).isNotNull(),
        () -> assertThat(retrievedValue).isEqualTo(intRequest)
    );
  }

  @Order(4)
  @DisplayName("만료 후 문자열 조회 시 null 반환")
  @Test
  void expiration_ofString() throws InterruptedException {

    // Given
    String key = "SAMPLE:EXPIRING_STR_100";
    String strRequest = "Expiring String";
    long duration = 1L;
    TimeUnit timeUnit = TimeUnit.SECONDS;

    // When
    redisComponent.setStringValue(key, strRequest, duration, timeUnit);
    TimeUnit.SECONDS.sleep(duration);

    // Then
    String retrievedValue = redisComponent.getStringValue(key);
    log.debug("retrievedValue : {}", retrievedValue);

    assertThat(retrievedValue).isEqualTo(null);
  }

  @Order(5)
  @DisplayName("동일한 키로 다른 타입 데이터 저장 시의 동작 확인")
  @Test
  void overwrite_withDifferentType() {

    // Given
    String key = "SAMPLE:OVERWRITE_100";
    String stringInitialValue = "Initial String";
    Integer intNewValue = 999;

    // When
    redisComponent.setStringValue(key, stringInitialValue, 10L, TimeUnit.MINUTES);
    String retrievedStringValue = redisComponent.getStringValue(key);

    redisComponent.setIntegerValue(key, intNewValue, 10L, TimeUnit.MINUTES);
    Integer retrievedIntValue = redisComponent.getIntegerValue(key);

    // Then
    log.debug("retrievedStringValue : {}", retrievedStringValue);
    log.debug("retrievedIntValue: {}", retrievedIntValue);

    assertAll(
        () -> assertThat(retrievedStringValue).isNotNull(),
        () -> assertThat(retrievedStringValue).isEqualTo(stringInitialValue),
        () -> assertThat(retrievedIntValue).isNotNull(),
        () -> assertThat(retrievedIntValue).isEqualTo(intNewValue)
    );
  }

  @Order(6)
  @DisplayName("문자열 삭제")
  @Test
  void deleteStringKey() {

    // Given
    String key = "SAMPLE:STR_101";
    String strValue = "Delete Test String";
    redisComponent.setStringValue(key, strValue, 10, TimeUnit.MINUTES);
    assertThat(redisComponent.getStringValue(key)).isNotNull();

    // When
    boolean deleted = redisComponent.deleteKey(key);

    // Then
    assertAll(
        () -> assertThat(deleted).isTrue(),
        () -> assertThat(redisComponent.getStringValue(key)).isNull()
    );
  }

  @Order(7)
  @DisplayName("객체 삭제")
  @Test
  void deleteObjectKey() {

    // Given
    String key = "SAMPLE:OBJECT_101";
    SampleDto sample = SampleDto.of("101", "Gildong", 25);
    redisComponent.setObjectValue(key, sample, 10, TimeUnit.MINUTES);
    assertThat(redisComponent.getObjectValue(key, new TypeReference<SampleDto>() { })).isNotNull();

    // When
    boolean deleted = redisComponent.deleteKey(key);

    // Then
    assertAll(
        () -> assertThat(deleted).isTrue(),
        () -> assertThat(redisComponent.getObjectValue(key, new TypeReference<Object>() { })).isNull()
    );
  }

  @Order(8)
  @DisplayName("정수 삭제")
  @Test
  void deleteIntegerKey() {

    // Given
    String key = "SAMPLE:INT_101";
    Integer intValue = 6789;
    redisComponent.setIntegerValue(key, intValue, 10, TimeUnit.MINUTES);
    assertThat(redisComponent.getIntegerValue(key)).isNotNull();

    // When
    boolean deleted = redisComponent.deleteKey(key);

    // Then
    assertAll(
        () -> assertThat(deleted).isTrue(),
        () -> assertThat(redisComponent.getIntegerValue(key)).isNull()
    );
  }

  @Getter
  @Builder
  @NoArgsConstructor
  @AllArgsConstructor(staticName = "of")
  @ToString
  public static class SampleDto {

    private String id;
    private String name;
    private int age;
  }
}

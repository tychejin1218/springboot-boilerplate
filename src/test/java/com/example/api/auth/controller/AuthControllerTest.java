package com.example.api.auth.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.api.auth.dto.AuthDto;
import com.example.api.common.type.ApiStatus;
import com.example.api.support.IntegrationTestSupport;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class AuthControllerTest extends IntegrationTestSupport {

  private static final String REGISTER_URL = "/auth/register";
  private static final String LOGIN_URL = "/auth/login";

  private static final String MEMBER_EMAIL_PREFIX = "tester";
  private static final String MEMBER_EMAIL_SUFFIX = "@example.com";
  private static final String MEMBER_PASSWORD = "password1!";
  private static final String MEMBER_NAME_PREFIX = "테스터";

  private static final String PATH_STATUS_CODE = "$.statusCode";
  private static final String PATH_MESSAGE = "$.message";
  private static final String PATH_DATA_TOKEN = "$.data.accessToken";

  @Autowired
  private MockMvc mockMvc;

  @Autowired
  private ObjectMapper objectMapper;

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("/auth/register: 회원가입")
  @Nested
  class TestRegister {

    @Order(1)
    @DisplayName("회원가입 성공")
    @Transactional
    @Test
    void register_success() throws Exception {

      // Given
      String uniqueId = UUID.randomUUID().toString().substring(0, 8);
      String memberName = MEMBER_NAME_PREFIX + uniqueId;
      String memberEmailPrefix = MEMBER_EMAIL_PREFIX + uniqueId;
      String memberEmail = memberEmailPrefix + MEMBER_EMAIL_SUFFIX;
      AuthDto.RegisterRequest registerRequest = AuthDto.RegisterRequest.builder()
          .email(memberEmail)
          .name(memberName)
          .password(MEMBER_PASSWORD)
          .build();

      // When
      ResultActions resultActions = mockMvc.perform(
          post(REGISTER_URL)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(registerRequest))
      );

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andDo(print());
    }
  }

  @TestMethodOrder(MethodOrderer.OrderAnnotation.class)
  @DisplayName("/auth/login: 로그인")
  @Nested
  class TestLogin {

    @Order(1)
    @DisplayName("로그인 성공")
    @Transactional
    @Test
    void login_success() throws Exception {

      // Given
      String memberEmail = MEMBER_EMAIL_PREFIX + MEMBER_EMAIL_SUFFIX;
      AuthDto.LoginRequest loginRequest = AuthDto.LoginRequest.builder()
          .email(memberEmail)
          .password(MEMBER_PASSWORD)
          .build();

      // When
      ResultActions resultActions = mockMvc.perform(
          post(LOGIN_URL)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(loginRequest))
      );

      // Then
      resultActions
          .andExpect(status().isOk())
          .andExpect(content().contentType(MediaType.APPLICATION_JSON))
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.OK.getCode()))
          .andExpect(jsonPath(PATH_MESSAGE).value(ApiStatus.OK.getMessage()))
          .andExpect(jsonPath(PATH_DATA_TOKEN).isNotEmpty())
          .andDo(print());
    }
  }
}

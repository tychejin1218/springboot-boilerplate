package com.example.api.auth.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.api.auth.dto.AuthDto;
import com.example.api.common.type.ApiStatus;
import com.example.api.config.web.TraceIdFilter;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@SpringBootTest
class AuthControllerTest extends IntegrationTestSupport {

  private static final String REGISTER_URL = "/auth/register";
  private static final String LOGIN_URL = "/auth/login";
  private static final String REFRESH_URL = "/auth/token/refresh";
  private static final String LOGOUT_URL = "/auth/logout";
  private static final String TODOS_URL = "/todos";
  private static final String HEALTH_URL = "/actuator/health";
  private static final String AUTHORIZATION = "Authorization";
  private static final String BEARER = "Bearer ";

  private static final String MEMBER_EMAIL_PREFIX = "tester";
  private static final String MEMBER_EMAIL_SUFFIX = "@example.com";
  private static final String MEMBER_PASSWORD = "password1!";
  private static final String MEMBER_NAME_PREFIX = "테스터";

  private static final String PATH_STATUS_CODE = "$.statusCode";
  private static final String PATH_MESSAGE = "$.message";
  private static final String PATH_DATA_TOKEN = "$.data.accessToken";
  private static final String PATH_DATA_REFRESH_TOKEN = "$.data.refreshToken";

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
          .andExpect(jsonPath(PATH_DATA_REFRESH_TOKEN).isNotEmpty())
          .andDo(print());
    }
  }

  @DisplayName("/auth/token/refresh, /auth/logout: 토큰 재발급, 로그아웃")
  @Nested
  class TestRefreshAndLogout {

    @DisplayName("재발급하면 새 토큰을 받고, 이전 리프레시 토큰은 쓸 수 없다")
    @Test
    void refresh_rotatesRefreshToken() throws Exception {

      // Given
      JsonNode loginTokens = login();
      String oldRefreshToken = loginTokens.get("refreshToken").asString();

      // When
      JsonNode refreshed = objectMapper.readTree(refresh(oldRefreshToken)
          .andExpect(status().isOk())
          .andExpect(jsonPath(PATH_DATA_TOKEN).isNotEmpty())
          .andReturn().getResponse().getContentAsString()).get("data");

      // Then
      assertThat(refreshed.get("refreshToken").asString()).isNotEqualTo(oldRefreshToken);
      refresh(oldRefreshToken)
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.AUTH_UNAUTHORIZED.getCode()));
      refresh(refreshed.get("refreshToken").asString()).andExpect(status().isOk());
    }

    @DisplayName("액세스 토큰으로는 재발급받을 수 없다")
    @Test
    void refresh_withAccessToken_unauthorized() throws Exception {
      refresh(login().get("accessToken").asString())
          .andExpect(status().isUnauthorized())
          .andExpect(jsonPath(PATH_STATUS_CODE).value(ApiStatus.AUTH_UNAUTHORIZED.getCode()));
    }

    @DisplayName("리프레시 토큰으로는 API 를 호출할 수 없다")
    @Test
    void api_withRefreshToken_unauthorized() throws Exception {

      JsonNode tokens = login();

      mockMvc.perform(get(TODOS_URL)
              .header(AUTHORIZATION, BEARER + tokens.get("refreshToken").asString()))
          .andExpect(status().isUnauthorized());
      mockMvc.perform(get(TODOS_URL)
              .header(AUTHORIZATION, BEARER + tokens.get("accessToken").asString()))
          .andExpect(status().isOk());
    }

    @DisplayName("리프레시 토큰이 비어 있으면 400")
    @Test
    void refresh_blank_badRequest() throws Exception {
      refresh("").andExpect(status().isBadRequest());
    }

    @DisplayName("로그아웃하면 리프레시 토큰으로 재발급받을 수 없다")
    @Test
    void logout_removesRefreshToken() throws Exception {

      JsonNode tokens = login();

      mockMvc.perform(post(LOGOUT_URL)
              .header(AUTHORIZATION, BEARER + tokens.get("accessToken").asString()))
          .andExpect(status().isOk());

      refresh(tokens.get("refreshToken").asString())
          .andExpect(status().isUnauthorized());
    }

    @DisplayName("토큰 없이 로그아웃하면 401")
    @Test
    void logout_withoutToken_unauthorized() throws Exception {
      mockMvc.perform(post(LOGOUT_URL))
          .andExpect(status().isUnauthorized());
    }

    private JsonNode login() throws Exception {
      String body = mockMvc.perform(post(LOGIN_URL)
              .contentType(MediaType.APPLICATION_JSON)
              .content(objectMapper.writeValueAsString(AuthDto.LoginRequest.builder()
                  .email(MEMBER_EMAIL_PREFIX + MEMBER_EMAIL_SUFFIX)
                  .password(MEMBER_PASSWORD)
                  .build())))
          .andExpect(status().isOk())
          .andReturn().getResponse().getContentAsString();
      return objectMapper.readTree(body).get("data");
    }

    private ResultActions refresh(String refreshToken) throws Exception {
      return mockMvc.perform(post(REFRESH_URL)
          .contentType(MediaType.APPLICATION_JSON)
          .content(objectMapper.writeValueAsString(AuthDto.RefreshRequest.builder()
              .refreshToken(refreshToken)
              .build())));
    }
  }

  @DisplayName("요청 추적 ID, 헬스 체크")
  @Nested
  class TestTraceIdAndHealth {

    @DisplayName("응답 헤더로 추적 ID 를 돌려주고, 형식에 맞는 요청 헤더 값은 이어서 쓴다")
    @Test
    void traceId_header() throws Exception {

      mockMvc.perform(get(TODOS_URL))
          .andExpect(header().exists(TraceIdFilter.HEADER));

      mockMvc.perform(get(TODOS_URL).header(TraceIdFilter.HEADER, "abc-123"))
          .andExpect(header().string(TraceIdFilter.HEADER, "abc-123"));

      // 형식에 맞지 않는 값은 버리고 새로 만든다 (로그 주입 방지)
      String generated = mockMvc.perform(get(TODOS_URL).header(TraceIdFilter.HEADER, "bad value!"))
          .andReturn().getResponse().getHeader(TraceIdFilter.HEADER);
      assertThat(generated).matches("^[a-f0-9]{16}$");
    }

    @DisplayName("헬스 체크는 인증 없이 호출할 수 있고, 다른 Actuator 경로는 열려 있지 않다")
    @Test
    void health_permitAll() throws Exception {

      mockMvc.perform(get(HEALTH_URL))
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.status").value("UP"))
          .andExpect(jsonPath("$.components").doesNotExist());

      mockMvc.perform(get("/actuator/env"))
          .andExpect(status().isUnauthorized());
    }
  }
}

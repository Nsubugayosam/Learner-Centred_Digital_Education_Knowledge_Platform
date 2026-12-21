package com.nilechainlabs.knowledge.library.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nilechainlabs.knowledge.config.SecurityConfig;
import com.nilechainlabs.knowledge.library.dto.ReaderStateResponse;
import com.nilechainlabs.knowledge.library.exception.GlobalExceptionHandler;
import com.nilechainlabs.knowledge.library.service.ReaderService;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** SR-API-003 / NFR-014: real MVC/security chain and production logging guard under Boot debug. */
@WebMvcTest(controllers = ReaderController.class, properties = {
    "debug=true",
    "spring.config.import=optional:file:src/main/resources/application.yml",
    "spring.security.oauth2.resourceserver.jwt.secret-key=TEST-ONLY-UNUSED-MOCK-DECODER"
})
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@ExtendWith(OutputCaptureExtension.class)
class ReaderValidationPrivacyTest {

  @Test
  void unknownWritesAndOperationalMetricsRemainDeniedToOrdinaryLearners() throws Exception {
    mvc.perform(post("/api/v1/curriculum/subjects").header("Authorization", "Bearer test-token")
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isForbidden());
    mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
            .get("/actuator/prometheus").header("Authorization", "Bearer test-token"))
        .andExpect(status().isForbidden());
  }

  private static final String PRIVATE_VALUE = "PrivateReaderInputCanary";
  private static final UUID USER_ID = UUID.randomUUID();
  private static final UUID RESOURCE_ID = UUID.randomUUID();
  private static final String BASE = "/api/v1/library/resources/" + RESOURCE_ID;

  @Autowired private MockMvc mvc;
  @MockitoBean private ReaderService service;
  @MockitoBean private JwtDecoder decoder;

  @BeforeEach
  void authenticatedCaller() {
    when(decoder.decode("test-token")).thenReturn(Jwt.withTokenValue("test-token")
        .header("alg", "HS256").subject("learner").claim("userId", USER_ID.toString()).build());
  }

  @ParameterizedTest
  @ValueSource(strings = {
      "{\"position\": PrivateReaderInputCanary}",
      "{\"position\":\"PrivateReaderInputCanary\",\"percentageComplete\":\"PrivateReaderInputCanary\"}",
      "{\"position\":\"PrivateReaderInputCanary\",\"percentageComplete\":{}}"
  })
  void unreadableReaderBodyIsSafe400(String body, CapturedOutput output) throws Exception {
    String response = mvc.perform(put(BASE + "/reader-state")
            .header("Authorization", "Bearer test-token")
            .contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"))
        .andExpect(jsonPath("$.message").value("A valid JSON request body is required."))
        .andExpect(jsonPath("$.path").value(BASE + "/reader-state"))
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
        .andReturn().getResponse().getContentAsString();
    assertPrivateInputAbsent(response, output);
    verifyNoInteractions(service);
  }

  @Test
  void malformedBookmarkIsSafe400(CapturedOutput output) throws Exception {
    String response = mvc.perform(post(BASE + "/bookmarks")
            .header("Authorization", "Bearer test-token").contentType(MediaType.APPLICATION_JSON)
            .content("{\"note\": PrivateReaderInputCanary}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"))
        .andReturn().getResponse().getContentAsString();
    assertPrivateInputAbsent(response, output);
    verifyNoInteractions(service);
  }

  @Test
  void missingBodyIsSafe400() throws Exception {
    mvc.perform(put(BASE + "/reader-state").header("Authorization", "Bearer test-token")
            .contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"));
    verifyNoInteractions(service);
  }

  @Test
  void anonymousMalformedRequestsAreStillDenied() throws Exception {
    mvc.perform(put(BASE + "/reader-state").contentType(MediaType.APPLICATION_JSON)
            .content("{\"position\": PrivateReaderInputCanary}"))
        .andExpect(status().isUnauthorized());
    mvc.perform(post(BASE + "/bookmarks").contentType(MediaType.APPLICATION_JSON)
            .content("{\"note\": PrivateReaderInputCanary}"))
        .andExpect(status().isUnauthorized());
    verifyNoInteractions(service);
  }

  @Test
  void validPrivateReaderStatePreservesIdentityWithoutDebugLogging(CapturedOutput output)
      throws Exception {
    when(service.upsertReaderState(eq(USER_ID), eq(RESOURCE_ID), any()))
        .thenReturn(ReaderStateResponse.builder().resourceId(RESOURCE_ID)
            .position(PRIVATE_VALUE).percentageComplete(new BigDecimal("50.25")).build());
    mvc.perform(put(BASE + "/reader-state").header("Authorization", "Bearer test-token")
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"position\":\"PrivateReaderInputCanary\",\"percentageComplete\":50.25}"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.position").value(PRIVATE_VALUE))
        .andExpect(jsonPath("$.percentageComplete").value(50.25));
    verify(service).upsertReaderState(eq(USER_ID), eq(RESOURCE_ID), any());
    assertThat(output.getAll()).doesNotContain(PRIVATE_VALUE);
  }

  private void assertPrivateInputAbsent(String response, CapturedOutput output) {
    assertThat(response).doesNotContain(PRIVATE_VALUE, "JsonParseException", "InvalidFormatException");
    assertThat(output.getAll()).doesNotContain(PRIVATE_VALUE, "JsonParseException", "InvalidFormatException");
  }
}

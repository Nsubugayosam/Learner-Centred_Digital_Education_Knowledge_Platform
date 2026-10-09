package com.nilechainlabs.authentication.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nilechainlabs.authentication.config.SecurityConfig;
import com.nilechainlabs.authentication.dto.PublicSignupRequest;
import com.nilechainlabs.authentication.dto.PublicSignupResponse;
import com.nilechainlabs.authentication.exception.GlobalExceptionHandler;
import com.nilechainlabs.authentication.service.AuthService;
import com.nilechainlabs.authentication.service.LoginHistoryService;
import com.nilechainlabs.authentication.service.PermissionService;
import com.nilechainlabs.authentication.service.RolePermissionService;
import com.nilechainlabs.authentication.service.RoleService;
import com.nilechainlabs.authentication.service.SessionService;
import com.nilechainlabs.authentication.service.UserRoleService;
import com.nilechainlabs.authentication.service.UserService;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Regression for API design sections 32/34 and security section 9; supports SR-SEC-001. */
@WebMvcTest(controllers = AuthController.class, properties = "debug=true")
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
@MockitoBean(types = {UserService.class, RoleService.class, PermissionService.class,
    RolePermissionService.class, UserRoleService.class, AuthService.class,
    SessionService.class, LoginHistoryService.class})
@ExtendWith(OutputCaptureExtension.class)
class AuthValidationPrivacyTest {

  private static final String SIGNUP = "/api/v1/auth/public/signup";

  @Autowired private MockMvc mvc;
  @Autowired private UserService userService;

  @BeforeEach
  void setCorrelation() {
    MDC.put("correlationId", "validation-regression");
  }

  @AfterEach
  void clearCorrelation() {
    MDC.remove("correlationId");
  }

  @Test
  void missingFieldsReturnSafe400WithoutEnteringSignupService() throws Exception {
    mvc.perform(post(SIGNUP).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.status").value(400))
        .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.message").value("Request validation failed."))
        .andExpect(jsonPath("$.path").value(SIGNUP))
        .andExpect(jsonPath("$.timestamp").exists())
        .andExpect(jsonPath("$.correlationId").value("validation-regression"))
        .andExpect(jsonPath("$.details.fieldErrors.length()").value(6))
        .andExpect(jsonPath("$.details.fieldErrors[*].field", hasItem("password")))
        .andExpect(jsonPath("$.details.fieldErrors[*].code", hasItem("NotBlank")));
    verifyNoInteractions(userService);
  }

  @Test
  void invalidEmailAndShortPasswordNeverAppearInResponseOrLogs(CapturedOutput output)
      throws Exception {
    String body = """
        {"firstName":"PrivateFirst","lastName":"PrivateLast","email":"private-invalid-email",
         "mobileNumber":"private-mobile","password":"Pvt7!","confirmPassword":"Pvt7!"}
        """;
    String response = mvc.perform(post(SIGNUP).contentType(MediaType.APPLICATION_JSON).content(body))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
        .andExpect(jsonPath("$.details.fieldErrors[*].field", hasItem("email")))
        .andExpect(jsonPath("$.details.fieldErrors[*].field", hasItem("password")))
        .andExpect(jsonPath("$.details.fieldErrors[*].code", hasItem("Email")))
        .andExpect(jsonPath("$.details.fieldErrors[*].code", hasItem("Size")))
        .andReturn().getResponse().getContentAsString();

    assertThat(response).doesNotContain("Pvt7!", "private-invalid-email", "PrivateFirst",
        "PrivateLast", "private-mobile", "rejectedValue", "defaultMessage");
    assertThat(output.getAll()).doesNotContain("Pvt7!", "private-invalid-email", "PrivateFirst",
        "PrivateLast", "private-mobile", "MethodArgumentNotValidException");
    verifyNoInteractions(userService);
  }

  @Test
  void malformedJsonReturnsSafe400WithoutLoggingParsingInput(CapturedOutput output)
      throws Exception {
    String response = mvc.perform(post(SIGNUP).contentType(MediaType.APPLICATION_JSON)
            .content("{\"password\": PrivateParsingSecret}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"))
        .andReturn().getResponse().getContentAsString();

    assertThat(response).doesNotContain("PrivateParsingSecret", "JsonParseException");
    assertThat(output.getAll()).doesNotContain("PrivateParsingSecret", "JsonParseException");
    verifyNoInteractions(userService);
  }

  @Test
  void missingBodyReturns400() throws Exception {
    mvc.perform(post(SIGNUP).contentType(MediaType.APPLICATION_JSON))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_BODY"));
    verifyNoInteractions(userService);
  }

  @Test
  void validSignupKeepsCreatedResponse() throws Exception {
    UUID userId = UUID.randomUUID();
    when(userService.publicSignup(any(PublicSignupRequest.class)))
        .thenReturn(new PublicSignupResponse(userId, "learner@example.com", "ACTIVE", "Created"));

    mvc.perform(post(SIGNUP).contentType(MediaType.APPLICATION_JSON).content("""
            {"firstName":"Test","lastName":"Learner","email":"learner@example.com",
             "mobileNumber":"0700000000","password":"ValidTestPassword8!",
             "confirmPassword":"ValidTestPassword8!"}
            """))
        .andExpect(status().isCreated())
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"))
        .andExpect(jsonPath("$.id").value(userId.toString()))
        .andExpect(jsonPath("$.status").value("ACTIVE"));
    verify(userService).publicSignup(any(PublicSignupRequest.class));
  }

  @Test
  void securityHeadersSurviveValidationAndAuthenticationErrors() throws Exception {
    mvc.perform(post(SIGNUP).contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    mvc.perform(get("/api/v1/auth/users"))
        .andExpect(status().isUnauthorized())
        .andExpect(header().string("X-Frame-Options", "DENY"))
        .andExpect(header().string("Cache-Control", "no-cache, no-store, max-age=0, must-revalidate"));
    verifyNoInteractions(userService);
  }

  @Test
  void anonymousAdministrationRemainsDenied() throws Exception {
    mvc.perform(get("/api/v1/auth/users")).andExpect(status().isUnauthorized());
    verifyNoInteractions(userService);
  }
}

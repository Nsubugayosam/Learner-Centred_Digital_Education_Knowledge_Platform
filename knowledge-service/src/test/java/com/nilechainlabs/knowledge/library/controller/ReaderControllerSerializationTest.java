package com.nilechainlabs.knowledge.library.controller;

import com.nilechainlabs.knowledge.library.dto.ReaderStateRequest;
import com.nilechainlabs.knowledge.library.dto.ReaderStateResponse;
import com.nilechainlabs.knowledge.library.service.ReaderService;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** SR-LIB-004 / CHG-011: actual MVC request/response binding with the patched Jackson family. */
class ReaderControllerSerializationTest {

    private final UUID userId = UUID.randomUUID();
    private final UUID resourceId = UUID.randomUUID();
    private ReaderService service;
    private MockMvc mvc;
    private JwtAuthenticationToken authentication;

    @BeforeEach
    void setUp() {
        service = mock(ReaderService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ReaderController(service)).build();
        authentication = new JwtAuthenticationToken(Jwt.withTokenValue("test-token")
                .header("alg", "HS256").subject("independent-learner")
                .claim("userId", userId.toString()).build());
        when(service.upsertReaderState(eq(userId), eq(resourceId), any()))
                .thenReturn(ReaderStateResponse.builder().resourceId(resourceId)
                        .position("chapter:2").percentageComplete(new BigDecimal("50.25")).build());
    }

    @ParameterizedTest
    @ValueSource(strings = {"50.25", "\"50.25\""})
    void preservesDecimalProgressAndAuthenticatedIdentity(String percentageJson) throws Exception {
        mvc.perform(put("/api/v1/library/resources/{resourceId}/reader-state", resourceId)
                        .principal(authentication).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":\"chapter:2\",\"percentageComplete\":"
                                + percentageJson + "}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.resourceId").value(resourceId.toString()))
                .andExpect(jsonPath("$.percentageComplete").value(50.25));

        ArgumentCaptor<ReaderStateRequest> request = ArgumentCaptor.forClass(ReaderStateRequest.class);
        verify(service).upsertReaderState(eq(userId), eq(resourceId), request.capture());
        assertEquals(new BigDecimal("50.25"), request.getValue().percentageComplete());
        assertEquals("chapter:2", request.getValue().position());
    }

    @Test
    void omittedPercentageRemainsAnOptionalPartialUpdate() throws Exception {
        mvc.perform(put("/api/v1/library/resources/{resourceId}/reader-state", resourceId)
                        .principal(authentication).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"position\":\"chapter:2\"}"))
                .andExpect(status().isOk());

        ArgumentCaptor<ReaderStateRequest> request = ArgumentCaptor.forClass(ReaderStateRequest.class);
        verify(service).upsertReaderState(eq(userId), eq(resourceId), request.capture());
        assertNull(request.getValue().percentageComplete());
    }
}

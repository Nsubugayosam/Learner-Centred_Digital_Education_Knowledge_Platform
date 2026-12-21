package com.nilechainlabs.knowledge.library.controller;

import com.nilechainlabs.knowledge.library.exception.GlobalExceptionHandler;
import com.nilechainlabs.knowledge.library.service.LibraryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LibraryControllerRequestValidationTest {

    private LibraryService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(LibraryService.class);
        mvc = MockMvcBuilders.standaloneSetup(new LibraryController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void missingConceptParameterIsAClientError() throws Exception {
        mvc.perform(get("/api/v1/library/resources"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_PARAMETER"));
        verifyNoInteractions(service);
    }

    @Test
    void invalidConceptParameterIsAClientErrorWithoutEchoingTheValue() throws Exception {
        mvc.perform(get("/api/v1/library/resources").param("conceptId", "private-invalid-value"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REQUEST_PARAMETER"))
                .andExpect(jsonPath("$.message").value("A required request parameter is missing or invalid."));
        verifyNoInteractions(service);
    }
}

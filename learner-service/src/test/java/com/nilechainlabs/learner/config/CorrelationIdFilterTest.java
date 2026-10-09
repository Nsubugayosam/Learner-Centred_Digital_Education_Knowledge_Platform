package com.nilechainlabs.learner.config;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CorrelationIdFilterTest {
  @AfterEach
  void clearContext() {
    MDC.remove("correlationId");
  }

  @Test
  void acceptedCorrelationIsAvailableAndPriorContextRestoredAfterFailure() {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    request.addHeader("X-Correlation-Id", "gateway-request-123");
    MDC.put("correlationId", "previous");
    assertThatThrownBy(() -> new CorrelationIdFilter().doFilter(request, response, (req, res) -> {
      assertThat(MDC.get("correlationId")).isEqualTo("gateway-request-123");
      throw new ServletException("test failure");
    })).isInstanceOf(ServletException.class);
    assertThat(response.getHeader("X-Correlation-Id")).isEqualTo("gateway-request-123");
    assertThat(MDC.get("correlationId")).isEqualTo("previous");
  }

  @Test
  void invalidCorrelationIsReplacedWithoutLeakingThreadContext() throws Exception {
    MockHttpServletRequest request = new MockHttpServletRequest();
    MockHttpServletResponse response = new MockHttpServletResponse();
    request.addHeader("X-Correlation-Id", "invalid value\nwith private data");
    new CorrelationIdFilter().doFilter(request, response, (req, res) -> {
      assertThat(MDC.get("correlationId")).matches("[a-f0-9-]{36}");
    });
    assertThat(response.getHeader("X-Correlation-Id")).matches("[a-f0-9-]{36}");
    assertThat(MDC.get("correlationId")).isNull();
  }
}

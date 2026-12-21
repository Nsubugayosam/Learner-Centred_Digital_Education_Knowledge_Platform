package com.nilechainlabs.laboratory.ai;

import org.springframework.boot.autoconfigure.web.client.RestClientBuilderConfigurer;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** ADR 0008: the Laboratory's only outbound HTTP client, resolving services through Eureka. */
@Configuration
public class AiClientConfig {
  /**
   * A discovery-aware builder. The configurer applies Boot's customizers, including the observation
   * that carries the trace to {@code ai-service} (AGENTS.md 45).
   */
  @Bean
  @LoadBalanced
  public RestClient.Builder loadBalancedRestClientBuilder(RestClientBuilderConfigurer configurer) {
    return configurer.configure(RestClient.builder());
  }
}

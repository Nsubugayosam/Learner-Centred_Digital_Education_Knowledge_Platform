package com.nilechainlabs.learning.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/** Direct backend bearer authentication; unknown APIs are denied by default. */
@Configuration
public class SecurityConfig {
  @Bean
  public JwtDecoder jwtDecoder(
      @Value("${spring.security.oauth2.resourceserver.jwt.secret-key}") String secret) {
    return JwtDecoderFactory.create(secret);
  }

  /** Permit only health probes and the implemented authenticated personal routes. */
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/v1/learning/goals").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/learning/goals").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/v1/learning/activities",
                "/api/v1/learning/activities/*").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/learning/activities").authenticated()
            .requestMatchers(HttpMethod.PATCH, "/api/v1/learning/activities/*").authenticated()
            .anyRequest().denyAll())
        .oauth2ResourceServer(oauth -> oauth.jwt(jwt -> { }))
        .build();
  }
}

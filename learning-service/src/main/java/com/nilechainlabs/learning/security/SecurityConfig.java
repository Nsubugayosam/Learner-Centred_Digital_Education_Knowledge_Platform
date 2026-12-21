package com.nilechainlabs.learning.security;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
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
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(jwt -> {
      Object claim = jwt.getClaims().get("authorities");
      if (!(claim instanceof List<?> values)) {
        return List.of();
      }
      return values.stream().filter(String.class::isInstance).map(String.class::cast)
          .filter(value -> !value.isBlank())
          .map(value -> (GrantedAuthority) new SimpleGrantedAuthority(value)).toList();
    });
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/actuator/prometheus", "/actuator/metrics/**")
                .hasAuthority("SYSTEM_CONFIG:VIEW")
            .requestMatchers(HttpMethod.GET, "/api/v1/learning/goals").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/learning/goals").authenticated()
            // Before the generic rule: an educator's assignment list needs the permission too.
            .requestMatchers(HttpMethod.GET, "/api/v1/learning/activities/assigned")
                .hasAuthority("LEARNING:ASSIGN")
            .requestMatchers(HttpMethod.GET, "/api/v1/learning/activities",
                "/api/v1/learning/activities/*").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/learning/activities").authenticated()
            .requestMatchers(HttpMethod.PATCH, "/api/v1/learning/activities/*").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/v1/learning/practice-sets",
                "/api/v1/learning/practice-attempts", "/api/v1/learning/practice-attempts/*",
                "/api/v1/learning/revision").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/learning/practice-sets/*/attempts",
                "/api/v1/learning/practice-attempts/*/responses",
                "/api/v1/learning/practice-attempts/*/complete", "/api/v1/learning/revision",
                "/api/v1/learning/revision/*/complete").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/v1/assessments/questions")
                .hasAuthority("ASSESSMENT:CREATE")
            .requestMatchers(HttpMethod.POST, "/api/v1/assessments/questions")
                .hasAuthority("ASSESSMENT:CREATE")
            .requestMatchers(HttpMethod.GET, "/api/v1/assessments/question-banks",
                "/api/v1/assessments/question-banks/*/questions")
                .hasAuthority("ASSESSMENT:CREATE")
            .requestMatchers(HttpMethod.POST, "/api/v1/assessments/question-banks",
                "/api/v1/assessments/question-banks/*/questions")
                .hasAuthority("ASSESSMENT:CREATE")
            // OPEN attempt-access policy (owner-approved): any authenticated learner, no
            // organisation/educator/coaching relationship. Declared BEFORE the authoring wildcard
            // matchers below (matched first) so these literal paths are never shadowed by the
            // stricter ASSESSMENT:CREATE requirement on "/api/v1/assessments/*".
            .requestMatchers(HttpMethod.GET, "/api/v1/assessments/published",
                "/api/v1/assessments/attempts", "/api/v1/assessments/attempts/*")
                .authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/assessments/*/attempts",
                "/api/v1/assessments/attempts/*/responses", "/api/v1/assessments/attempts/*/submit")
                .authenticated()
            .requestMatchers(HttpMethod.GET, "/api/v1/assessments", "/api/v1/assessments/*",
                "/api/v1/assessments/*/items")
                .hasAuthority("ASSESSMENT:CREATE")
            .requestMatchers(HttpMethod.POST, "/api/v1/assessments", "/api/v1/assessments/*/items",
                "/api/v1/assessments/*/publish")
                .hasAuthority("ASSESSMENT:CREATE")
            .anyRequest().denyAll())
        .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
            jwt.jwtAuthenticationConverter(converter)))
        .build();
  }
}

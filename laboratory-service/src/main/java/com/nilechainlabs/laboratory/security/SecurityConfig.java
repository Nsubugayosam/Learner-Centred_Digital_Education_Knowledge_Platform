package com.nilechainlabs.laboratory.security;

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

  /** Permit only health probes and the implemented laboratory routes. */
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
            // Governance needs the review permission; publishing is checked again in the service.
            .requestMatchers("/api/v1/laboratory/governance/**").hasAuthority("LABORATORY:REVIEW")
            .requestMatchers(HttpMethod.GET, "/api/v1/laboratory/experiments",
                "/api/v1/laboratory/experiments/*", "/api/v1/laboratory/attempts",
                "/api/v1/laboratory/attempts/*").authenticated()
            // Attempts are owner-checked in AttemptService; only published versions can be started.
            .requestMatchers(HttpMethod.POST, "/api/v1/laboratory/experiments/*/attempts",
                "/api/v1/laboratory/attempts/*/actions",
                "/api/v1/laboratory/attempts/*/measurements",
                "/api/v1/laboratory/attempts/*/observations",
                "/api/v1/laboratory/attempts/*/notebook",
                "/api/v1/laboratory/attempts/*/complete",
                "/api/v1/laboratory/attempts/*/explain").authenticated()
            .anyRequest().denyAll())
        .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
            jwt.jwtAuthenticationConverter(converter)))
        .build();
  }
}

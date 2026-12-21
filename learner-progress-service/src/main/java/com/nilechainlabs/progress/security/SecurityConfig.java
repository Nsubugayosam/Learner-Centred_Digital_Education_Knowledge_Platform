package com.nilechainlabs.progress.security;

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
            .requestMatchers(HttpMethod.GET, "/api/v1/progress/evidence").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/v1/progress/concepts",
                "/api/v1/progress/concepts/**").authenticated()
            .requestMatchers(HttpMethod.GET, "/api/v1/progress/recommendations").authenticated()
            // Security doc 14/156: permission AND relationship. The permission is checked here;
            // relationship scope (never the role alone) in CoachingAccessService.
            .requestMatchers(HttpMethod.GET, "/api/v1/progress/learners/*/concepts")
                .hasAuthority("PROGRESS:VIEW")
            .anyRequest().denyAll())
        .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
            jwt.jwtAuthenticationConverter(converter)))
        .build();
  }
}

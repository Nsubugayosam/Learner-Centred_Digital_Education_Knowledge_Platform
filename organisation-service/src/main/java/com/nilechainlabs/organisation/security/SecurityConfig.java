package com.nilechainlabs.organisation.security;

import java.util.List;
import java.util.stream.Stream;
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
import org.springframework.security.web.access.expression.WebExpressionAuthorizationManager;

/** Direct backend bearer authentication; unknown APIs are denied by default. */
@Configuration
public class SecurityConfig {
  @Bean
  public JwtDecoder jwtDecoder(
      @Value("${spring.security.oauth2.resourceserver.jwt.secret-key}") String secret) {
    return JwtDecoderFactory.create(secret);
  }

  /** Permit only health probes and the implemented coaching-relationship routes. */
  @Bean
  public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(jwt -> {
      Object permissionsClaim = jwt.getClaims().get("authorities");
      Object rolesClaim = jwt.getClaims().get("roles");
      Stream<String> permissions = permissionsClaim instanceof List<?> values
          ? values.stream().filter(String.class::isInstance).map(String.class::cast)
          : Stream.empty();
      Stream<String> roles = rolesClaim instanceof List<?> values
          ? values.stream().filter(String.class::isInstance).map(String.class::cast)
              .filter(value -> !value.isBlank()).map(value -> "ROLE_" + value)
          : Stream.empty();
      return Stream.concat(permissions, roles).filter(value -> !value.isBlank()).distinct()
          .map(value -> (GrantedAuthority) new SimpleGrantedAuthority(value)).toList();
    });
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(session ->
            session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**").permitAll()
            .requestMatchers(HttpMethod.GET, "/actuator/prometheus", "/actuator/metrics/**")
                .hasAuthority("SYSTEM_CONFIG:VIEW")
            .requestMatchers(HttpMethod.POST, "/api/v1/organisations/coach-relationships")
                .hasAuthority("COACHING:CREATE")
            // Party checks (learner or tutor of that relationship) are enforced in the service:
            // a role or authority never implies access to a particular learner (AGENTS.md 86).
            .requestMatchers(HttpMethod.GET, "/api/v1/organisations/coach-relationships",
                "/api/v1/organisations/coach-relationships/*").authenticated()
            .requestMatchers(HttpMethod.PATCH, "/api/v1/organisations/coach-relationships/*")
                .authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/organisations/coach-relationships/*/end")
                .authenticated()
            // Organisations and memberships: membership/admin checks are in OrganisationService.
            .requestMatchers(HttpMethod.POST, "/api/v1/organisations")
                .hasAuthority("ORGANISATION:CREATE")
            .requestMatchers(HttpMethod.GET, "/api/v1/organisations/memberships/by-user/*")
                .access(new WebExpressionAuthorizationManager("hasAuthority('USER:VIEW') and "
                    + "(hasAuthority('ROLE_ADMIN') or hasAuthority('ROLE_SUPER_ADMIN'))"))
            .requestMatchers(HttpMethod.GET, "/api/v1/organisations", "/api/v1/organisations/*",
                "/api/v1/organisations/*/memberships", "/api/v1/organisations/*/memberships/*")
                .authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/organisations/*/memberships",
                "/api/v1/organisations/*/memberships/*/end").authenticated()
            .requestMatchers(HttpMethod.PATCH, "/api/v1/organisations/*/memberships/*")
                .authenticated()
            // School structure: admin, membership and SCHOOL-type checks are in SchoolService.
            .requestMatchers(HttpMethod.GET, "/api/v1/organisations/*/classes",
                "/api/v1/organisations/*/enrolments",
                "/api/v1/organisations/*/educator-assignments",
                "/api/v1/organisations/*/academic-years", "/api/v1/organisations/*/streams",
                "/api/v1/organisations/*/subject-offerings",
                "/api/v1/organisations/*/programmes", "/api/v1/organisations/*/cohorts",
                "/api/v1/organisations/*/cohort-enrolments",
                "/api/v1/organisations/*/cohort-assignments").authenticated()
            .requestMatchers(HttpMethod.POST, "/api/v1/organisations/*/classes",
                "/api/v1/organisations/*/enrolments",
                "/api/v1/organisations/*/educator-assignments",
                "/api/v1/organisations/*/academic-years", "/api/v1/organisations/*/streams",
                "/api/v1/organisations/*/subject-offerings",
                "/api/v1/organisations/*/programmes", "/api/v1/organisations/*/cohorts",
                "/api/v1/organisations/*/cohort-enrolments",
                "/api/v1/organisations/*/cohort-assignments").authenticated()
            .anyRequest().denyAll())
        .oauth2ResourceServer(oauth -> oauth.jwt(jwt ->
            jwt.jwtAuthenticationConverter(converter)))
        .build();
  }
}

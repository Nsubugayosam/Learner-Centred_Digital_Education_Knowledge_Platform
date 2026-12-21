package com.nilechainlabs.knowledge.config;

import com.nilechainlabs.knowledge.library.security.JwtAuthenticationConverterFactory;
import com.nilechainlabs.knowledge.library.security.JwtDecoderFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/** Shared bearer infrastructure; public discovery and authenticated private reader routes. */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${spring.security.oauth2.resourceserver.jwt.secret-key}")
    private String jwtSecret;

    @Bean
    public JwtDecoder jwtDecoder() {
        return JwtDecoderFactory.create(jwtSecret);
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session ->
                session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/loggers/**", "/actuator/prometheus", "/actuator/metrics/**")
                    .hasAuthority("SYSTEM_CONFIG:VIEW")
                // Phase 5 minimal authoring: DRAFT -> PUBLISHED lifecycle only, gated the same
                // way every other authoring surface in this platform is (compare
                // ASSESSMENT:CREATE in learning-service). No subject authoring, no archiving.
                // Explicit recovery capability with its own authority, never implied by CREATE.
                .requestMatchers(HttpMethod.POST, "/api/v1/curriculum/admin/backfill-publication-facts")
                    .hasAuthority("CURRICULUM:BACKFILL")
                .requestMatchers(HttpMethod.POST, "/api/v1/curriculum/concepts",
                        "/api/v1/curriculum/concepts/*/publish").hasAuthority("CURRICULUM:CREATE")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/curriculum/concepts/*")
                    .hasAuthority("CURRICULUM:CREATE")
                .requestMatchers(HttpMethod.POST, "/api/v1/library/resources",
                        "/api/v1/library/resources/*/publish").hasAuthority("LIBRARY:CREATE")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/library/resources/*")
                    .hasAuthority("LIBRARY:CREATE")
                .requestMatchers("/api/v1/library/resources/*/content",
                        "/api/v1/library/resources/*/file", "/api/v1/library/resources/*/highlights",
                        "/api/v1/library/resources/*/annotations", "/api/v1/library/highlights/**",
                        "/api/v1/library/annotations/**").authenticated()
                .requestMatchers("/api/v1/library/resources/*/reader-state", "/api/v1/library/bookmarks",
                        "/api/v1/library/bookmarks/**",
                        "/api/v1/library/resources/*/bookmarks").authenticated()
                .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/**",
                        "/api/v1/curriculum/**", "/api/v1/library/resources",
                        "/api/v1/library/resources/*", "/api/v1/library/v3/api-docs/**",
                        "/swagger-ui.html", "/swagger-ui/**").permitAll()
                .anyRequest().denyAll())
            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(JwtAuthenticationConverterFactory.create())));

        return http.build();
    }
}

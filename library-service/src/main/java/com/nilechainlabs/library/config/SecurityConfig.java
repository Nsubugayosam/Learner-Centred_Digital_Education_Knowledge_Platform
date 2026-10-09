package com.nilechainlabs.library.config;

import com.nilechainlabs.library.security.JwtAuthenticationConverterFactory;
import com.nilechainlabs.library.security.JwtDecoderFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Discovering resource metadata (title/description/mapping) is public, same reasoning as
 * curriculum-service's SecurityConfig. Reader state and bookmarks are personal data and require
 * authentication — matchers are ordered so these more specific paths are evaluated before the
 * general {@code /api/v1/library/**} permitAll catch-all (Spring Security takes the first
 * matching rule). Actual resource *content* delivery (object storage, access classification
 * enforcement) is a separate, later concern not built here.
 */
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
                .requestMatchers("/actuator/loggers/**").hasAuthority("SYSTEM_CONFIG:VIEW")
                .requestMatchers("/api/v1/library/resources/*/content",
                        "/api/v1/library/resources/*/file", "/api/v1/library/resources/*/highlights",
                        "/api/v1/library/resources/*/annotations", "/api/v1/library/highlights/**",
                        "/api/v1/library/annotations/**").authenticated()
                .requestMatchers("/api/v1/library/resources/*/reader-state", "/api/v1/library/bookmarks",
                        "/api/v1/library/bookmarks/**",
                        "/api/v1/library/resources/*/bookmarks").authenticated()
                .anyRequest().permitAll())
            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(JwtAuthenticationConverterFactory.create())));

        return http.build();
    }
}

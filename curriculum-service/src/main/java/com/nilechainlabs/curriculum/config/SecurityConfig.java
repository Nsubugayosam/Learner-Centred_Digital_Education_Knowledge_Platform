package com.nilechainlabs.curriculum.config;

import com.nilechainlabs.curriculum.security.JwtAuthenticationConverterFactory;
import com.nilechainlabs.curriculum.security.JwtDecoderFactory;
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
 * This first slice is read-only — browsing published curriculum content does not require
 * authentication (AGENTS.md §96: an independent learner browses/reads without organisation
 * membership, and curriculum reference data isn't sensitive). The JWT resource-server
 * infrastructure is wired up regardless, ready for the write/authoring endpoints Phase 1's
 * content-governance work will add later (those must add explicit authorization at that time,
 * not inherit this permitAll by accident).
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
                .anyRequest().permitAll())
            .oauth2ResourceServer(oauth2 ->
                oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(JwtAuthenticationConverterFactory.create())));

        return http.build();
    }
}

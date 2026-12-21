package com.nilechainlabs.apigateway.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.GatewayFilterSpec;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;

import com.nilechainlabs.apigateway.filter.AuthenticationFilter;
import com.nilechainlabs.apigateway.filter.LoggingFilter;

/**
 * The platform's route table. Each route follows the same layered filter pattern: rate-limit →
 * logging → auth filter (skipped for public/unauthenticated routes) → circuit breaker.
 * {@code authentication-service}, {@code learner-service}, {@code knowledge-service} (Curriculum
 * + Library modules, CHG-019), {@code learning-service} (Learning + Assessment modules, CHG-019)
 * and {@code learner-progress-service} are deployed today, as is {@code notification-service}
 * (CHG-054), whose SSE route stays declared ahead of any SSE endpoint existing there since the
 * ticket infrastructure ({@code SseTicketController}/{@code SseTicketStore}) is wired to it. Add
 * further services here the same way — one {@code .route(...)} block
 * per service, path predicate(s) matching its {@code /api/v1/<resource>/**} surface, targeting
 * {@code lb://<SERVICE-ID>}.
 */
@Configuration
public class GatewayConfig {

    private final AuthenticationFilter authFilter;
    private final LoggingFilter loggingFilter;
    private final KeyResolver userKeyResolver;
    private final InMemoryRateLimiter defaultRateLimiter;
    private final InMemoryRateLimiter authLoginRateLimiter;

    public GatewayConfig(AuthenticationFilter authFilter,
                         LoggingFilter loggingFilter,
                         KeyResolver userKeyResolver,
                         @Qualifier("defaultRateLimiter") InMemoryRateLimiter defaultRateLimiter,
                         @Qualifier("authLoginRateLimiter") InMemoryRateLimiter authLoginRateLimiter) {
        this.authFilter = authFilter;
        this.loggingFilter = loggingFilter;
        this.userKeyResolver = userKeyResolver;
        this.defaultRateLimiter = defaultRateLimiter;
        this.authLoginRateLimiter = authLoginRateLimiter;
    }

    /** The general authenticated-traffic bucket, attached to every proxied route except the SSE
     *  stream (a long-lived connection consuming exactly one request is not what this control is
     *  for) and auth/login (which gets a dedicated stricter bucket instead). */
    private GatewayFilterSpec withDefaultRateLimit(GatewayFilterSpec f) {
        return f.requestRateLimiter(c -> c
                .setRateLimiter(defaultRateLimiter)
                .setKeyResolver(userKeyResolver)
                .setStatusCode(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Bean
    public RouteLocator customRouteLocator(RouteLocatorBuilder builder) {
        return builder.routes()

                // /auth/login is the free credential-stuffing target — declared BEFORE the general
                // auth-service route below (matched first) so it gets the dedicated strict bucket
                // instead of the default one. POST-only: GET/OPTIONS on this path (e.g. CORS
                // preflight) fall through to the general route rather than consuming the strict bucket.
                .route("auth-service-login", r -> r.path("/api/v1/auth/login").and().method(HttpMethod.POST)
                        .filters(f -> f
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .requestRateLimiter(c -> c
                                        .setRateLimiter(authLoginRateLimiter)
                                        .setKeyResolver(userKeyResolver)
                                        .setStatusCode(HttpStatus.TOO_MANY_REQUESTS))
                                .circuitBreaker(c -> c
                                        .setName("authPublicCB")
                                        .setFallbackUri("forward:/fallback/auth")))
                        .uri("lb://AUTHENTICATION-SERVICE"))

                .route("auth-service", r -> r.path("/api/v1/auth/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("authPublicCB")
                                        .setFallbackUri("forward:/fallback/auth")))
                        .uri("lb://AUTHENTICATION-SERVICE"))

                // Users/roles/permissions live on authentication-service's own /api/v1/auth/**
                // controller surface — rewritten here so the frontend can address them at their
                // natural resource paths.
                .route("auth-service-protected", r -> r.path(
                                "/api/v1/users/**", "/api/v1/roles/**", "/api/v1/permissions/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .rewritePath("/api/v1/(?<segment>.*)", "/api/v1/auth/${segment}")
                                .circuitBreaker(c -> c.setName("authCB").setFallbackUri("forward:/fallback/auth")))
                        .uri("lb://AUTHENTICATION-SERVICE"))

                // API-docs path must be public, matching auth-service's own "auth-service" route —
                // declared BEFORE the general learner-service route below (matched first) so
                // Swagger UI can fetch the spec without a token, same as every other service's docs.
                .route("learner-service-docs", r -> r.path("/api/v1/learners/v3/api-docs")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("learnerCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://LEARNER-SERVICE"))

                // Public, read-only browsing surface (the Curriculum module's own SecurityConfig
                // permits all GET requests in this first slice) — no authFilter, matching how
                // auth-service's public endpoints are routed.
                .route("knowledge-curriculum", r -> r.path("/api/v1/curriculum/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .rewritePath("/api/v1/curriculum/v3/api-docs",
                                        "/api/v1/library/v3/api-docs")
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("curriculumCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://KNOWLEDGE-SERVICE"))

                // Reader state and bookmarks are personal data — authFilter required. Declared
                // BEFORE the general Library module route below (matched first) so these specific
                // paths don't fall through to the public catch-all. Mirrors the Library module's own
                // SecurityConfig ordering.
                .route("knowledge-library-personal", r -> r.path(
                                "/api/v1/library/resources/*/reader-state", "/api/v1/library/bookmarks",
                                "/api/v1/library/bookmarks/**",
                                "/api/v1/library/resources/*/bookmarks",
                                "/api/v1/library/resources/*/content", "/api/v1/library/resources/*/file",
                                "/api/v1/library/resources/*/highlights", "/api/v1/library/resources/*/annotations",
                                "/api/v1/library/highlights/**", "/api/v1/library/annotations/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("libraryCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://KNOWLEDGE-SERVICE"))

                // Public, read-only discovery surface — same pattern as Curriculum module above.
                .route("knowledge-library", r -> r.path("/api/v1/library/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("libraryCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://KNOWLEDGE-SERVICE"))

                .route("learning-service", r -> r.path("/api/v1/learning/**", "/api/v1/assessments/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("learningCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://LEARNING-SERVICE"))

                .route("learner-service", r -> r.path("/api/v1/learners/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("learnerCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://LEARNER-SERVICE"))

                .route("learner-progress-service", r -> r.path("/api/v1/progress/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("progressCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://LEARNER-PROGRESS-SERVICE"))

                // Phase 6 (CHG-040): organisation-service owns coaching relationships (and later
                // organisations/memberships). Party checks live in the service, not here.
                .route("organisation-service", r -> r.path("/api/v1/organisations/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("organisationCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://ORGANISATION-SERVICE"))

                // Phase 7 (CHG-055): read-only audit records; AUDIT:VIEW is enforced in the service.
                .route("audit-service", r -> r.path("/api/v1/audit/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("auditCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://AUDIT-SERVICE"))

                // Phase 7 (CHG-058): derived, read-only analytics; scope is enforced in the service.
                .route("analytics-service", r -> r.path("/api/v1/analytics/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("analyticsCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://ANALYTICS-SERVICE"))

                // ADR 0008: an explanation waits on a model, so it is declared BEFORE the general
                // Laboratory route, with its own breaker and longer limit. Slow or failed answers
                // must never count against laboratoryCB, or an AI problem could stop experiments
                // (LAB-SR-060).
                .route("laboratory-explanation", r -> r.path("/api/v1/laboratory/attempts/*/explain")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("laboratoryAiCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://LABORATORY-SERVICE"))

                // Phase 8 (CHG-061): Virtual Laboratory; all scientific outcomes come from the service.
                .route("laboratory-service", r -> r.path("/api/v1/laboratory/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("laboratoryCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://LABORATORY-SERVICE"))

                // Phase 5 foundation only (CHG-033): health + an authenticated diagnostic route.
                // No RAG/model-call route exists yet — see the Phase 5 phase note.
                .route("ai-service", r -> r.path("/api/v1/ai/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("aiCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://AI-SERVICE"))

                // SSE push: a long-lived stream, not a fail-fast RPC call — must be declared BEFORE
                // the general notification-service route below (matched first) so it never picks up
                // that route's circuit breaker. Resilience4j's default TimeLimiter would otherwise
                // treat "still open, no response yet" as a timeout and kill the connection almost
                // immediately. No requestRateLimiter here either — a rate limiter counting "requests"
                // against a connection meant to stay open indefinitely is the wrong control for this route.
                .route("notification-service-sse", r -> r.path("/api/v1/notifications/sse/**")
                        .filters(f -> f
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config())))
                        .uri("lb://NOTIFICATION-SERVICE"))

                .route("notification-service", r -> r.path("/api/v1/notifications/**")
                        .filters(f -> withDefaultRateLimit(f)
                                .filter(loggingFilter.apply(new LoggingFilter.Config()))
                                .filter(authFilter.apply(new AuthenticationFilter.Config()))
                                .circuitBreaker(c -> c
                                        .setName("notificationCB")
                                        .setFallbackUri("forward:/fallback/generic")))
                        .uri("lb://NOTIFICATION-SERVICE"))

                .build();
    }
}

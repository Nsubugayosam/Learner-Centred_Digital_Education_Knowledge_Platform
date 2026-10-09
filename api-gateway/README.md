# api-gateway

The platform's single external entry point (Spring Cloud Gateway). The frontend never talks to
internal services directly — every request comes through here. Per this platform's backend
architecture, this service owns only infrastructure concerns (routing, CORS, rate limiting, request
filtering, correlation IDs, gateway-level security) and must never contain business logic or be the
sole authorization layer — each business service independently re-checks authorization on every
request.

## Responsibilities

- Routes requests to backend services registered in Eureka (`lb://SERVICE-ID`).
- Delegates authentication to `authentication-service`'s `/auth/validate` endpoint per request
  (`AuthenticationFilter`) and forwards the resolved identity downstream as headers.
- Rate limiting (per-JVM token buckets — see `RateLimiterConfig`/`InMemoryRateLimiter`), circuit
  breaking (Resilience4j), retries, and request correlation IDs (`LoggingFilter`).
- Blocks external access to any `/internal/**` path (`InternalPathDenyFilter`) and normalizes/
  decodes request paths before any allow/deny decision (`GatewayPathNormalizer`).
- Canonicalizes client-IP headers (`TrustedClientIpForwardingFilter`) so downstream services can
  trust `X-Real-IP`/`X-Forwarded-For`.
- Aggregates platform-wide health/circuit-breaker state for ops (`PlatformOpsController`, requires
  `SYSTEM_CONFIG:VIEW`).
- Issues short-lived SSE tickets (`SseTicketController`/`SseTicketStore`) so browser `EventSource`
  connections — which can't set an `Authorization` header — can still authenticate.
- Platform-wide maintenance-mode toggle (`MaintenanceModeFilter`, env var `MAINTENANCE_MODE`).

## Project structure

```
src/main/java/com/nilechainlabs/apigateway/
  ApiGatewayApplication.java
  config/     GatewayConfig (route table), RateLimiterConfig, SecurityConfig (CORS only —
              real auth is per-route, see AuthenticationFilter), WebClientConfig, DemoDataInitializer
  controller/ HealthController, FallbackController, PlatformOpsController, SseTicketController
  filter/     AuthenticationFilter, LoggingFilter, MaintenanceModeFilter, InternalPathDenyFilter,
              TrustedClientIpForwardingFilter, ActuatorLoggersAuthorizationFilter, GatewayPathNormalizer
  security/   SseTicketStore, JwtClaimsSupport, SchedulerLockExempt
  exception/  GlobalExceptionHandler, ErrorResponse
```

## Route table

Authentication owns `/api/v1/auth/**`, users, roles and permissions. Phase 1 adds Learner,
Curriculum and Library routes; personal reader/content routes require authentication while
published catalogue metadata is public. Phase 2 adds authenticated `/api/v1/learning/**` routing
to `LEARNING-SERVICE` through the same rate limit, logging and circuit-breaker filters. Learning
independently validates bearer tokens and owns goal authorization. Default retries apply only to
GET, so creating a goal is not automatically retried by Gateway.

Notification routes (including SSE) remain declared ahead of that service's deployment. Eureka
discovery-created routes remain disabled; registering a service does not expose it automatically.

## Configuration

| Variable | Default | Purpose |
|---|---|---|
| `API_GATEWAY_PORT` | `8080` | HTTP port |
| `JWT_SECRET` | *(required)* | Shared HS512 secret for reading token claims (rate-limit keying) |
| `EUREKA_URL` | `http://discovery-service:8761/eureka/` | Eureka registry |
| `AUTHENTICATION_SERVICE_URL` | `http://authentication-service:8081` | Where `/auth/validate` is called |
| `CORS_ALLOWED_ORIGINS` | localhost only | Comma-separated allowed origin patterns |
| `MAINTENANCE_MODE` | `false` | Platform-wide read-only lockdown for mutating requests |
| `TRUSTED_PROXY_CIDRS` | RFC1918 + loopback | CIDRs allowed to supply `X-Forwarded-For` |

## Running locally

```bash
mvn spring-boot:run
```

## Testing

```bash
mvn clean verify
```

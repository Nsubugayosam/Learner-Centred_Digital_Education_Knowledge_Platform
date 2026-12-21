package com.nilechainlabs.apigateway.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "eureka.client.enabled=false"
        }
)
class GatewayConfigRouteExposureTest {

    @Autowired
    private RouteLocator routeLocator;

    private Route routeById(String id) {
        return routeLocator.getRoutes()
                .filter(route -> id.equals(route.getId()))
                .blockFirst(Duration.ofSeconds(5));
    }

    @Test
    void authServiceProtectedRouteCoversUsersRolesAndPermissions() {
        Route route = routeById("auth-service-protected");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://AUTHENTICATION-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/users/**");
        assertThat(route.getPredicate().toString()).contains("/api/v1/roles/**");
        assertThat(route.getPredicate().toString()).contains("/api/v1/permissions/**");
    }

    @Test
    void authLoginRouteIsOrderedBeforeGeneralAuthRoute() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block(Duration.ofSeconds(5));

        assertThat(routeIds).isNotNull();
        assertThat(routeIds.indexOf("auth-service-login"))
                .isGreaterThanOrEqualTo(0)
                .isLessThan(routeIds.indexOf("auth-service"));
    }

    /**
     * The SSE stream must be matched before the general notification route (both share the
     * {@code /api/v1/notifications/**} prefix), otherwise it would pick up that route's circuit
     * breaker and rate limiter — wrong controls for a long-lived connection.
     */
    @Test
    void notificationSseRouteIsOrderedBeforeGeneralNotificationRoute() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block(Duration.ofSeconds(5));

        assertThat(routeIds).isNotNull();
        assertThat(routeIds.indexOf("notification-service-sse"))
                .isGreaterThanOrEqualTo(0)
                .isLessThan(routeIds.indexOf("notification-service"));
    }

    @Test
    void consolidatedRoutesRetainPublicDomainPaths() {
        for (String module : List.of("curriculum", "library")) {
            Route route = routeById("knowledge-" + module);
            assertThat(route).isNotNull();
            assertThat(route.getUri().toString()).isEqualTo("lb://KNOWLEDGE-SERVICE");
            assertThat(route.getPredicate().toString()).contains("/api/v1/" + module + "/**");
        }
        Route learning = routeById("learning-service");
        assertThat(learning.getUri().toString()).isEqualTo("lb://LEARNING-SERVICE");
        assertThat(learning.getPredicate().toString())
                .contains("/api/v1/learning/**", "/api/v1/assessments/**");
    }

    @Test
    void aiServiceRouteCoversTheAiPrefixOnly() {
        Route route = routeById("ai-service");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://AI-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/ai/**");
    }

    @Test
    void organisationServiceRouteCoversTheOrganisationsPrefixOnly() {
        Route route = routeById("organisation-service");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://ORGANISATION-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/organisations/**");
    }

    @Test
    void notificationServiceRouteCoversTheNotificationsPrefixOnly() {
        Route route = routeById("notification-service");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://NOTIFICATION-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/notifications/**");
    }

    @Test
    void auditServiceRouteCoversTheAuditPrefixOnly() {
        Route route = routeById("audit-service");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://AUDIT-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/audit/**");
    }

    @Test
    void analyticsServiceRouteCoversTheAnalyticsPrefixOnly() {
        Route route = routeById("analytics-service");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://ANALYTICS-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/analytics/**");
    }

    @Test
    void anExplanationHasItsOwnBreakerAndIsMatchedBeforeTheGeneralLaboratoryRoute() {
        List<String> ids = routeLocator.getRoutes().map(Route::getId).collectList().block();
        assertThat(ids.indexOf("laboratory-explanation")).isGreaterThanOrEqualTo(0)
                .isLessThan(ids.indexOf("laboratory-service"));
        assertThat(routeById("laboratory-explanation").getPredicate().toString())
                .contains("/api/v1/laboratory/attempts/*/explain");
    }

    @Test
    void laboratoryServiceRouteCoversTheLaboratoryPrefixOnly() {
        Route route = routeById("laboratory-service");

        assertThat(route).isNotNull();
        assertThat(route.getUri().toString()).isEqualTo("lb://LABORATORY-SERVICE");
        assertThat(route.getPredicate().toString()).contains("/api/v1/laboratory/**");
    }

    @Test
    void noBancassuranceRoutesRemain() {
        List<String> routeIds = routeLocator.getRoutes()
                .map(Route::getId)
                .collectList()
                .block(Duration.ofSeconds(5));

        assertThat(routeIds).isNotNull();
        assertThat(routeIds).noneMatch(id -> id.contains("policy")
                || id.contains("finance")
                || id.contains("insurer")
                || id.contains("sacco")
                || id.contains("integration-adapter")
                || id.contains("product-service")
                || id.contains("orchestration")
                || id.contains("assistant")
                || id.contains("reconciliation")
                || id.contains("configuration-service")
                || id.contains("abac"));
    }
}

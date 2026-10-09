package com.nilechainlabs.apigateway.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.boot.context.properties.source.ConfigurationPropertySources;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.cloud.gateway.config.GatewayProperties;
import org.springframework.cloud.gateway.discovery.DiscoveryLocatorProperties;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.io.FileSystemResource;

/** Verifies deployment binding after the Gateway 4.3 property-prefix migration. */
class DeploymentConfigurationTest {

  @Test
  void deploymentPreservesGetRetriesAndDisablesDiscoveryCreatedRoutes() throws Exception {
    var source = (MapPropertySource) new YamlPropertySourceLoader()
        .load("deployment", new FileSystemResource("src/main/resources/application.yml")).getFirst();
    var binder = new Binder(ConfigurationPropertySources.from(source));
    String prefix = "spring.cloud.gateway.server.webflux";
    var gateway = binder.bind(prefix, Bindable.of(GatewayProperties.class)).get();
    var discovery = binder.bind(prefix + ".discovery.locator",
        Bindable.of(DiscoveryLocatorProperties.class)).get();

    assertThat(discovery.isEnabled()).isFalse();
    assertThat(source.containsProperty(prefix + ".discovery.locator.enabled")).isTrue();
    assertThat(gateway.getDefaultFilters()).hasSize(1);
    var retry = gateway.getDefaultFilters().getFirst();
    assertThat(retry.getName()).isEqualTo("Retry");
    assertThat(retry.getArgs()).containsEntry("retries", "3").containsEntry("methods", "GET")
        .containsEntry("statuses", "BAD_GATEWAY, SERVICE_UNAVAILABLE, GATEWAY_TIMEOUT")
        .containsEntry("backoff.firstBackoff", "100ms").containsEntry("backoff.maxBackoff", "1000ms");
    assertThat(source.containsProperty("spring.cloud.gateway.default-filters[0].name")).isFalse();
  }
}

package com.nilechainlabs.knowledge.library;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.FileSystemResource;

import static org.assertj.core.api.Assertions.assertThat;

/** Parses deployment configuration separately: test application.yml replaces it at test runtime. */
class DeploymentConfigurationTest {
  @Test
  void deploymentYamlParsesAndBoundsProducerWaits() {
    YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
    yaml.setResources(new FileSystemResource("src/main/resources/application.yml"));
    var properties = yaml.getObject();
    assertThat(properties).isNotNull();
    assertThat(properties.getProperty("spring.kafka.producer.properties.max.block.ms"))
        .isEqualTo("5000");
    assertThat(properties.getProperty("spring.kafka.producer.properties.request.timeout.ms"))
        .isEqualTo("5000");
    assertThat(properties.getProperty("spring.kafka.producer.properties.delivery.timeout.ms"))
        .isEqualTo("10000");
  }
}

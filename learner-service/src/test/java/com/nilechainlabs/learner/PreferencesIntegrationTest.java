package com.nilechainlabs.learner;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nilechainlabs.learner.exception.BusinessException;
import com.nilechainlabs.learner.service.LearnerPreferencesService;
import com.nilechainlabs.learner.service.LearnerService;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {"eureka.client.enabled=false", "app.outbox.scheduling-enabled=false"})
@Testcontainers(disabledWithoutDocker = true)
class PreferencesIntegrationTest {
  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
  @Autowired LearnerService learners;
  @Autowired LearnerPreferencesService preferences;
  @Autowired JdbcTemplate jdbc;

  @Test
  void independentProfilesKeepPreferencesPrivateAndRejectUnapprovedChoicesAtomically() {
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();
    var profile = learners.createForUser(first);
    learners.createForUser(second);
    assertThat(profile.id()).isNotEqualTo(first);
    assertThat(profile.status()).isEqualTo("ACTIVE");
    assertThat(preferences.get(first)).containsEntry("textSize", "medium");
    preferences.update(first, Map.of("textSize", "large", "theme", "dark"));
    assertThat(preferences.get(first)).containsEntry("theme", "dark").containsEntry("textSize", "large");
    assertThat(preferences.get(second)).containsEntry("theme", "system").containsEntry("textSize", "medium");
    assertThatThrownBy(() -> preferences.update(first, Map.of("theme", "light", "organisationId", "other")))
        .isInstanceOf(BusinessException.class);
    assertThat(preferences.get(first)).containsEntry("theme", "dark");
    assertThat(jdbc.queryForObject("SELECT count(*) FROM learner_preferences WHERE learner_id=?",
        Integer.class, profile.id())).isEqualTo(2);
    assertThat(jdbc.queryForObject("SELECT count(*) FROM outbox_events"
        + " WHERE event_type='LearnerUpdated' AND partition_key=?", Integer.class,
        profile.id().toString())).isEqualTo(1);
    String event = jdbc.queryForObject("SELECT envelope::text FROM outbox_events"
        + " WHERE event_type='LearnerUpdated' AND partition_key=?", String.class,
        profile.id().toString());
    assertThat(event).contains("\"eventVersion\": 1", "\"aggregateType\": \"Learner\"")
        .doesNotContain("large", "dark", "organisationId");
  }
}

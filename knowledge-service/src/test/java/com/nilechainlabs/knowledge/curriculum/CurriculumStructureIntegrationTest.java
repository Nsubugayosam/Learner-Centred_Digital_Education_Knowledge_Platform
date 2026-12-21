package com.nilechainlabs.knowledge.curriculum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nilechainlabs.knowledge.curriculum.controller.CurriculumStructureController;
import com.nilechainlabs.knowledge.curriculum.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.curriculum.service.CurriculumService;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {"eureka.client.enabled=false", "app.seed-starter-catalogue=true",
    "app.outbox.scheduling-enabled=false", "spring.kafka.listener.auto-startup=false"})
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class CurriculumStructureIntegrationTest {
  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
  @Autowired CurriculumStructureController structure;
  @Autowired CurriculumService curriculum;
  @Autowired JdbcTemplate jdbc;
  @Autowired jakarta.persistence.EntityManager entities;

  @Test
  void publishedFrameworkLeadsToTopicConceptOutcomeAndPrerequisite() {
    var framework = UUID.fromString("10000000-0000-0000-0000-000000000001");
    var subject = UUID.fromString("20000000-0000-0000-0000-000000000001");
    var chemistry = UUID.fromString("20000000-0000-0000-0000-000000000002");
    var topic = UUID.fromString("30000000-0000-0000-0000-000000000001");
    var chemTopic = UUID.fromString("30000000-0000-0000-0000-000000000101");
    var concept = UUID.fromString("30000000-0000-0000-0000-000000000002");
    var titration = UUID.fromString("30000000-0000-0000-0000-000000000102");
    assertThat(structure.frameworks()).anyMatch(row -> framework.equals(row.get("id")));
    assertThat(structure.levels(framework)).hasSize(1);
    assertThat(curriculum.listPublishedSubjects()).extracting("id").contains(subject, chemistry);
    assertThat(curriculum.listTopLevelConcepts(subject)).extracting("id").contains(topic);
    assertThat(curriculum.listTopLevelConcepts(chemistry)).extracting("id").contains(chemTopic);
    assertThat(curriculum.listChildConcepts(topic)).hasSize(2);
    assertThat(curriculum.listChildConcepts(chemTopic)).hasSize(3).extracting("id")
        .contains(titration);
    assertThat(structure.outcomes(concept)).hasSize(1);
    assertThat(structure.outcomes(titration)).hasSize(1);
    assertThat(structure.relationships(concept).getFirst()).containsEntry("relationshipType", "PREREQUISITE_OF");
    assertThat(structure.relationships(titration).getFirst()).containsEntry("relationshipType", "RELATED_TO");
    assertThat(jdbc.queryForList(
        "SELECT partition_key FROM outbox_events WHERE event_type = 'ConceptPublished'",
        String.class)).contains(concept.toString(), titration.toString());
    jdbc.update("UPDATE concepts SET status='DRAFT' WHERE id=?", concept);
    entities.clear();
    assertThatThrownBy(() -> curriculum.getConcept(concept)).isInstanceOf(ResourceNotFoundException.class);
    assertThat(curriculum.listChildConcepts(topic)).hasSize(1);
    assertThat(structure.outcomes(concept)).isEmpty();
    assertThat(structure.relationships(concept)).isEmpty();
    jdbc.update("UPDATE subjects SET status='DRAFT' WHERE id=?", subject);
    entities.clear();
    assertThatThrownBy(() -> curriculum.listTopLevelConcepts(subject)).isInstanceOf(ResourceNotFoundException.class);
  }
}

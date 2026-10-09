package com.nilechainlabs.curriculum;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nilechainlabs.curriculum.controller.CurriculumStructureController;
import com.nilechainlabs.curriculum.exception.ResourceNotFoundException;
import com.nilechainlabs.curriculum.service.CurriculumService;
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

@SpringBootTest(properties = {"eureka.client.enabled=false", "app.seed-starter-catalogue=true"})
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
    var topic = UUID.fromString("30000000-0000-0000-0000-000000000001");
    var concept = UUID.fromString("30000000-0000-0000-0000-000000000002");
    assertThat(structure.frameworks()).anyMatch(row -> framework.equals(row.get("id")));
    assertThat(structure.levels(framework)).hasSize(1);
    assertThat(curriculum.listTopLevelConcepts(subject)).extracting("id").contains(topic);
    assertThat(curriculum.listChildConcepts(topic)).hasSize(2);
    assertThat(structure.outcomes(concept)).hasSize(1);
    assertThat(structure.relationships(concept).getFirst()).containsEntry("relationshipType", "PREREQUISITE_OF");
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

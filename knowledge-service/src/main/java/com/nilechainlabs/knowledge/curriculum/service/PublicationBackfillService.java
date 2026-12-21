package com.nilechainlabs.knowledge.curriculum.service;

import com.nilechainlabs.knowledge.kafka.KnowledgeEventWriter;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Explicit recovery capability (never a normal publication path): emits the {@code
 * ConceptPublished} fact for concepts that are already PUBLISHED but never had one, which is the
 * case for the curated starter curriculum loaded by the demo seeder. Without it, consumers that
 * build knowledge-derived projections from events (Learner Progress' concept-to-subject map, the
 * AI index) can never learn about those concepts, so relationship-scoped access fails closed.
 *
 * <p>Idempotent: a concept that already has a ConceptPublished outbox row is skipped, so running it
 * again emits nothing. Bounded per call; repeat until it reports zero. Consumers are already
 * idempotent on the event id and on the concept id.
 */
@Service
public class PublicationBackfillService {
  private static final int BATCH = 500;
  private final JdbcTemplate jdbc;
  private final KnowledgeEventWriter events;

  public PublicationBackfillService(JdbcTemplate jdbc, KnowledgeEventWriter events) {
    this.jdbc = jdbc;
    this.events = events;
  }

  /** Emits missing ConceptPublished facts for up to one batch and returns how many it wrote. */
  @Transactional
  public int backfillConcepts() {
    // Serialises concurrent operators; the outbox existence check then makes the result exact.
    jdbc.execute("SELECT pg_advisory_xact_lock(hashtext('knowledge.backfill.concepts'))");
    List<Map<String, Object>> missing = jdbc.queryForList("""
        SELECT c.id, c.subject_id, c.parent_concept_id, c.name FROM concepts c
        WHERE c.status = 'PUBLISHED' AND NOT EXISTS (
          SELECT 1 FROM outbox_events o
          WHERE o.event_type = 'ConceptPublished' AND o.partition_key = c.id::text)
        ORDER BY c.id LIMIT ?
        """, BATCH);
    for (Map<String, Object> row : missing) {
      Map<String, Object> payload = new LinkedHashMap<>();
      payload.put("conceptId", row.get("id"));
      payload.put("subjectId", row.get("subject_id"));
      payload.put("parentConceptId", row.get("parent_concept_id"));
      payload.put("name", row.get("name"));
      payload.put("status", "PUBLISHED");
      payload.put("version", 1);
      events.fact("ConceptPublished", "Concept", (UUID) row.get("id"), Instant.now(), payload);
    }
    return missing.size();
  }
}

package com.nilechainlabs.knowledge.curriculum.controller;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** SR-CUR-001/002/003: published authoritative structure, entirely curriculum-owned. */
@RestController
@RequestMapping("/api/v1/curriculum")
public class CurriculumStructureController {
  private final JdbcTemplate jdbc;

  public CurriculumStructureController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @GetMapping("/frameworks")
  public List<Map<String, Object>> frameworks() {
    return jdbc.queryForList("SELECT * FROM curriculum_frameworks"
        + " WHERE status='PUBLISHED' ORDER BY name");
  }

  /** Lists ordered levels belonging to a published framework. */
  @GetMapping("/frameworks/{id}/levels")
  public List<Map<String, Object>> levels(@PathVariable UUID id) {
    return jdbc.queryForList("""
        SELECT l.id, l.name, l.sequence_number AS "sequenceNumber" FROM education_levels l
        JOIN curriculum_frameworks f ON f.id=l.curriculum_id
        WHERE f.id=? AND f.status='PUBLISHED' ORDER BY l.sequence_number
        """, id);
  }

  /** Exposes outcomes only through published concepts and subjects. */
  @GetMapping("/concepts/{id}/outcomes")
  public List<Map<String, Object>> outcomes(@PathVariable UUID id) {
    return jdbc.queryForList("""
        SELECT o.id, o.description FROM learning_outcomes o JOIN concepts c ON c.id=o.concept_id
        JOIN subjects s ON s.id=c.subject_id
        WHERE c.id=? AND c.status='PUBLISHED' AND s.status='PUBLISHED'
          AND o.status='PUBLISHED' ORDER BY o.description
        """, id);
  }

  /** Exposes relationships only when both endpoints are published. */
  @GetMapping("/concepts/{id}/relationships")
  public List<Map<String, Object>> relationships(@PathVariable UUID id) {
    return jdbc.queryForList("""
        SELECT r.id, r.source_concept_id AS "sourceConceptId",
          r.target_concept_id AS "targetConceptId", r.relationship_type AS "relationshipType",
          s.name AS "sourceName", t.name AS "targetName"
        FROM concept_relationships r JOIN concepts s ON s.id=r.source_concept_id
        JOIN concepts t ON t.id=r.target_concept_id
        JOIN subjects ss ON ss.id=s.subject_id JOIN subjects ts ON ts.id=t.subject_id
        WHERE (s.id=? OR t.id=?) AND s.status='PUBLISHED' AND t.status='PUBLISHED'
          AND ss.status='PUBLISHED' AND ts.status='PUBLISHED'
        ORDER BY r.relationship_type, s.name, t.name
        """, id, id);
  }

  /** Connects the framework and its levels to subject browsing. */
  @GetMapping("/frameworks/{id}/subjects")
  public List<Map<String, Object>> subjects(@PathVariable UUID id) {
    return jdbc.queryForList("""
        SELECT s.id, s.name, s.code, l.name AS "levelName" FROM subjects s
        JOIN curriculum_frameworks f ON f.id=s.curriculum_id
        LEFT JOIN education_levels l ON l.id=s.level_id
        WHERE f.id=? AND f.status='PUBLISHED' AND s.status='PUBLISHED'
        ORDER BY l.sequence_number,s.name
        """, id);
  }
}

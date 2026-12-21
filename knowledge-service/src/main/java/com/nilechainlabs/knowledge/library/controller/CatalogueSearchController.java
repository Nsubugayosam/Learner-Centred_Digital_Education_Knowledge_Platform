package com.nilechainlabs.knowledge.library.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** SR-LIB-001/002: bounded search of published metadata with logical curriculum filters. */
@RestController
public class CatalogueSearchController {
  private final JdbcTemplate jdbc;

  public CatalogueSearchController(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  /** Searches only published, readable metadata using parameterized domain filters. */
  @GetMapping("/api/v1/library/resources/search")
  public List<Map<String, Object>> search(@RequestParam(defaultValue = "") String q,
      @RequestParam(required = false) UUID subjectId, @RequestParam(required = false) UUID topicId,
      @RequestParam(required = false) UUID conceptId,
      @RequestParam(required = false) UUID learningOutcomeId,
      @RequestParam(defaultValue = "") String resourceType,
      @RequestParam(defaultValue = "") String author) {
    StringBuilder sql = new StringBuilder("""
        SELECT DISTINCT r.id, r.title, r.description, r.resource_type AS "resourceType",
          r.language, r.access_classification AS "accessClassification", b.author, b.publisher
        FROM resources r LEFT JOIN resource_curriculum_mappings m ON m.resource_id=r.id
        LEFT JOIN books b ON b.resource_id=r.id
        WHERE r.status='PUBLISHED' AND r.access_classification IN ('PUBLIC','AUTHENTICATED')
          AND (lower(r.title) LIKE ? OR lower(coalesce(r.description,'')) LIKE ?)
        """);
    List<Object> args = new ArrayList<>();
    String term = "%" + q.strip().toLowerCase(java.util.Locale.ROOT) + "%";
    args.add(term);
    args.add(term);
    UUID[] ids = {subjectId, topicId, conceptId, learningOutcomeId};
    String[] columns = {"subject_id", "topic_id", "concept_id", "learning_outcome_id"};
    for (int index = 0; index < ids.length; index++) {
      if (ids[index] != null) {
        sql.append(" AND m.").append(columns[index]).append("=?");
        args.add(ids[index]);
      }
    }
    if (!resourceType.isBlank()) {
      sql.append(" AND r.resource_type=?");
      args.add(resourceType);
    }
    if (!author.isBlank()) {
      sql.append(" AND lower(b.author) LIKE ?");
      args.add("%" + author.toLowerCase(java.util.Locale.ROOT) + "%");
    }
    sql.append(" ORDER BY r.title, r.id LIMIT 100");
    return jdbc.queryForList(sql.toString(), args.toArray());
  }
}

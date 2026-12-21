package com.nilechainlabs.knowledge.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.flyway.FlywayMigrationStrategy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** ADR 0002: preserve both applied histories without renumbering or changing SQL checksums. */
@Configuration
public class KnowledgeMigrations {
  @Bean
  public FlywayMigrationStrategy knowledgeMigrationStrategy() {
    return primary -> {
      // "knowledge" is new, post-consolidation, service-wide infrastructure (e.g. the shared
      // outbox) -- not a historical artifact of either pre-consolidation service, so it gets
      // its own migration history rather than curriculum's or library's.
      for (String module : new String[] {"curriculum", "library", "knowledge"}) {
        Flyway.configure().dataSource(primary.getConfiguration().getDataSource())
            .schemas("knowledge_schema").defaultSchema("knowledge_schema")
            .table("flyway_" + module + "_history").locations("classpath:db/" + module)
            // A fresh second module shares a nonempty schema; version zero skips no migration.
            .baselineOnMigrate(true).baselineVersion("0").cleanDisabled(true).load().migrate();
      }
    };
  }
}

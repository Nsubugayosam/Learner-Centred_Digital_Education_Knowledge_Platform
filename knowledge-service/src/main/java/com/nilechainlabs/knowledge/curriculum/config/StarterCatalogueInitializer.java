package com.nilechainlabs.knowledge.curriculum.config;

import com.nilechainlabs.knowledge.curriculum.service.PublicationBackfillService;
import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

/** Optional, idempotent curated development knowledge; preserves all existing records. */
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.seed-starter-catalogue", havingValue = "true")
public class StarterCatalogueInitializer implements ApplicationRunner {
  private final DataSource dataSource;
  private final PublicationBackfillService backfill;

  public StarterCatalogueInitializer(DataSource dataSource, PublicationBackfillService backfill) {
    this.dataSource = dataSource;
    this.backfill = backfill;
  }

  @Override
  public void run(ApplicationArguments args) {
    new ResourceDatabasePopulator(new ClassPathResource("db/demo/starter-catalogue.sql"))
        .execute(dataSource);
    backfill.backfillConcepts();
  }
}

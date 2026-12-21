package com.nilechainlabs.learning.practice;

import javax.sql.DataSource;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Optional immutable development practice; follows the existing Curriculum starter convention. */
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.seed-starter-practice", havingValue = "true")
public class StarterPracticeInitializer implements ApplicationRunner {
  private final DataSource source;

  public StarterPracticeInitializer(DataSource source) {
    this.source = source;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    new ResourceDatabasePopulator(new ClassPathResource("db/demo/starter-practice.sql"))
        .execute(source);
  }
}

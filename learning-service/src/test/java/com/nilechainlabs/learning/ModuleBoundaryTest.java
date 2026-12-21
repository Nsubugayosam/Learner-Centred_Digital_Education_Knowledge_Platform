package com.nilechainlabs.learning;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class ModuleBoundaryTest {
  @Test
  void assessmentAndPracticeKeepSeparateDomainAndPersistenceOwnership() throws Exception {
    try (var paths = Files.walk(Path.of("src/main/java/com/nilechainlabs/learning"))) {
      for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
        String source = Files.readString(path);
        if (path.toString().contains("assessment")) {
          for (String other : new String[] {"practice", "revision", "activity", "goal"}) {
            assertThat(source).as(path.toString())
                .doesNotContain("import com.nilechainlabs.learning." + other + ".");
          }
        } else {
          assertThat(source).as(path.toString())
              .doesNotContain("import com.nilechainlabs.learning.assessment.")
              .doesNotContain("FROM assessment_", "INTO assessment_", "UPDATE assessment_");
        }
      }
    }
  }
}

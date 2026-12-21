package com.nilechainlabs.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** No dependency on another module's internals; no additional architecture-test dependency. */
class ModuleBoundaryTest {
  @Test
  void curriculumAndLibraryDoNotImportEachOthersInternals() throws Exception {
    for (String module : new String[] {"curriculum", "library"}) {
      String other = module.equals("curriculum") ? "library" : "curriculum";
      try (var paths = Files.walk(Path.of("src/main/java/com/nilechainlabs/knowledge/" + module))) {
        for (Path path : paths.filter(p -> p.toString().endsWith(".java")).toList()) {
          assertThat(Files.readString(path)).as(path.toString())
              .doesNotContain("import com.nilechainlabs.knowledge." + other + ".");
        }
      }
    }
  }
}

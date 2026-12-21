package com.nilechainlabs.knowledge.library.config;

import com.nilechainlabs.knowledge.library.service.LibraryObjectStore;
import com.nilechainlabs.knowledge.library.service.ResourceContentService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Curated local fixture: logical curriculum IDs, no cross-service queries or runtime coupling. */
@Component
@Profile("!prod")
@ConditionalOnProperty(name = "app.seed-starter-library", havingValue = "true")
public class StarterLibraryInitializer implements ApplicationRunner {
  private final JdbcTemplate jdbc;
  private final LibraryObjectStore store;

  public StarterLibraryInitializer(JdbcTemplate jdbc, LibraryObjectStore store) {
    this.jdbc = jdbc;
    this.store = store;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) throws Exception {
    seed("40000000-0000-0000-0000-000000000001", "Linear equations: a first guide", "BOOK",
        "linear-equations.txt", "30000000-0000-0000-0000-000000000002",
        "30000000-0000-0000-0000-000000000004");
    seed("40000000-0000-0000-0000-000000000002", "Equality and balance", "ARTICLE",
        "equality.txt", "30000000-0000-0000-0000-000000000003",
        "30000000-0000-0000-0000-000000000006");
  }

  private void seed(String resource, String title, String type, String filename,
      String concept, String outcome) throws Exception {
    UUID id = UUID.fromString(resource);
    byte[] bytes = new ClassPathResource("starter/" + filename).getContentAsByteArray();
    String checksum = ResourceContentService.sha256(bytes);
    String key = "starter/" + resource + "/" + checksum + ".txt";
    // Content-addressed objects are immutable in meaning; a retry writes identical bytes.
    store.putStarter(key, bytes);
    jdbc.update("""
        INSERT INTO resources (id,resource_type,title,description,status,language,
          access_classification,created_at,updated_at)
        VALUES (?,?,?,?,'PUBLISHED','en','AUTHENTICATED',now(),now()) ON CONFLICT DO NOTHING
        """, id, type, title, "An original starter reading for independent learners.");
    UUID book = stable(resource + "/book");
    jdbc.update("INSERT INTO books VALUES (?,?,?,?) ON CONFLICT DO NOTHING", book, id,
        "Platform learning team", "Open Learning Starter");
    jdbc.update("""
        INSERT INTO editions (id,book_id,edition_number,publication_date)
        VALUES (?,?,1,DATE '2026-10-08') ON CONFLICT DO NOTHING
        """, stable(resource + "/edition/1"), book);
    jdbc.update("""
        INSERT INTO resource_files (id,resource_id,storage_key,mime_type,file_size,checksum,version)
        VALUES (?,?,?,'text/plain',?,?,1) ON CONFLICT DO NOTHING
        """, stable(resource + "/file/1"), id, key, bytes.length, checksum);
    jdbc.update("""
        INSERT INTO resource_curriculum_mappings
          (id,resource_id,concept_id,subject_id,topic_id,learning_outcome_id,created_at)
        VALUES (?,?,?,'20000000-0000-0000-0000-000000000001',
          '30000000-0000-0000-0000-000000000001',?,now()) ON CONFLICT DO NOTHING
        """, stable(resource + "/mapping"), id, UUID.fromString(concept), UUID.fromString(outcome));
  }

  private static UUID stable(String value) {
    return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
  }
}

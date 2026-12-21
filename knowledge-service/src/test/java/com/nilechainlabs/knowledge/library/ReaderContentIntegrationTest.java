package com.nilechainlabs.knowledge.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.nilechainlabs.knowledge.library.controller.CatalogueSearchController;
import com.nilechainlabs.knowledge.library.exception.BusinessException;
import com.nilechainlabs.knowledge.library.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.library.service.LibraryObjectStore;
import com.nilechainlabs.knowledge.library.service.LibraryService;
import com.nilechainlabs.knowledge.library.service.ReaderNotesService;
import com.nilechainlabs.knowledge.library.service.ReaderNotesService.Mark;
import com.nilechainlabs.knowledge.library.service.ResourceContentService;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.kafka.listener.auto-startup=false"})
@Testcontainers(disabledWithoutDocker = true)
class ReaderContentIntegrationTest {
  @Container @ServiceConnection
  static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine");
  @MockitoBean LibraryObjectStore store;
  @Autowired JdbcTemplate jdbc;
  @Autowired ResourceContentService content;
  @Autowired ReaderNotesService notes;
  @Autowired LibraryService library;
  @Autowired CatalogueSearchController search;
  UUID resource;
  UUID first;
  UUID second;
  final byte[] bytes = "Equality is balanced.\n\nApply the same operation to both sides.".getBytes(StandardCharsets.UTF_8);

  @BeforeEach
  void fixture() {
    resource = UUID.randomUUID();
    first = UUID.randomUUID();
    second = UUID.randomUUID();
    jdbc.update("INSERT INTO resources VALUES (?, 'ARTICLE', 'Reader integration fixture', '', 'PUBLISHED', 'en', 'AUTHENTICATED', now(), now())", resource);
    jdbc.update("INSERT INTO resource_files (id,resource_id,storage_key,mime_type,file_size,checksum,version) VALUES (?,?,?,'text/plain',?,?,1)",
        UUID.randomUUID(), resource, resource.toString(), bytes.length, ResourceContentService.sha256(bytes));
    for (UUID user : new UUID[] {first, second}) {
      jdbc.update("INSERT INTO learner_projections VALUES (?,?,?,now())", UUID.randomUUID(), user, UUID.randomUUID());
    }
    when(store.read(anyString())).thenReturn(bytes);
  }

  @Test
  void contentUsesVerifiedObjectBytesAndRejectsCorruptionOrUnpublishedResources() {
    assertThat(content.content(resource)).containsEntry("version", 1);
    assertThat(content.metadata(resource)).doesNotContainKeys("storage_key", "storageKey");
    when(store.read(anyString())).thenReturn("corrupted".getBytes(StandardCharsets.UTF_8));
    assertThatThrownBy(() -> content.content(resource)).isInstanceOf(BusinessException.class);
    jdbc.update("UPDATE resources SET status='DRAFT' WHERE id=?", resource);
    assertThatThrownBy(() -> content.content(resource)).isInstanceOf(ResourceNotFoundException.class);
    assertThatThrownBy(() -> library.getResource(resource)).isInstanceOf(ResourceNotFoundException.class);
    assertThat(search.search("Reader integration fixture", null, null, null, null, "", ""))
        .noneMatch(row -> resource.equals(row.get("id")));
  }

  @Test
  void ownerOnlyNotesAndHighlightsSurviveReadsAndRejectForeignUpdates() {
    UUID note = (UUID) notes.create(first, resource, new Mark(1, 0, null, null, "Private idea"), false).get("id");
    UUID highlight = (UUID) notes.create(first, resource, new Mark(1, 0, 0, 8, null), true).get("id");
    assertThat(notes.list(second, resource, false)).isEmpty();
    assertThat(notes.list(second, resource, true)).isEmpty();
    assertThatThrownBy(() -> notes.updateNote(second, note, "Foreign update")).isInstanceOf(ResourceNotFoundException.class);
    assertThatThrownBy(() -> notes.remove(second, note, false)).isInstanceOf(ResourceNotFoundException.class);
    assertThatThrownBy(() -> notes.remove(second, highlight, true)).isInstanceOf(ResourceNotFoundException.class);
    notes.updateNote(first, note, "Updated private idea");
    assertThat(notes.list(first, resource, false).getFirst()).containsEntry("content", "Updated private idea");
    assertThat(notes.list(first, resource, true)).hasSize(1);
    notes.remove(first, note, false);
    notes.remove(first, highlight, true);
    assertThat(notes.list(first, resource, false)).isEmpty();
    assertThat(notes.list(first, resource, true)).isEmpty();
  }

  @Test
  void invalidAnchorsVersionsAndBlankNotesNeverCreateRows() {
    for (Mark mark : new Mark[] {new Mark(2, 0, 0, 3, null), new Mark(1, -1, 0, 3, null),
        new Mark(1, 0, 5, 2, null), new Mark(1, 0, 0, 999, null)}) {
      assertThatThrownBy(() -> notes.create(first, resource, mark, true)).isInstanceOf(BusinessException.class);
    }
    assertThatThrownBy(() -> notes.create(first, resource, new Mark(1, 0, null, null, " "), false))
        .isInstanceOf(BusinessException.class);
    assertThat(notes.list(first, resource, true)).isEmpty();
    assertThat(notes.list(first, resource, false)).isEmpty();
  }
}

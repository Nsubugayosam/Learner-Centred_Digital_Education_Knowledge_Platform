package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.library.exception.BusinessException;
import com.nilechainlabs.knowledge.library.exception.LearnerNotProjectedException;
import com.nilechainlabs.knowledge.library.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** SR-LIB-006/007: private versioned selections and annotations owned by the current learner. */
@Service
public class ReaderNotesService {
  /** Versioned paragraph or text-selection input; contains no client-controlled owner. */
  public record Mark(Integer fileVersion, Integer paragraphIndex, Integer startOffset,
                     Integer endOffset, String content) { }

  private final JdbcTemplate jdbc;
  private final ResourceContentService content;

  public ReaderNotesService(JdbcTemplate jdbc, ResourceContentService content) {
    this.jdbc = jdbc;
    this.content = content;
  }

  private UUID learner(UUID userId) {
    var ids = jdbc.queryForList("SELECT learner_id FROM learner_projections WHERE user_id=?",
        UUID.class, userId);
    if (ids.isEmpty()) {
      throw new LearnerNotProjectedException();
    }
    return ids.getFirst();
  }

  private static String table(boolean highlight) {
    return highlight ? "highlights" : "resource_annotations";
  }

  /** Lists only the authenticated learner's marks for a readable resource. */
  public List<Map<String, Object>> list(UUID userId, UUID resourceId, boolean highlight) {
    UUID owner = learner(userId);
    content.metadata(resourceId);
    String fields = highlight ? "start_offset AS \"startOffset\", end_offset AS \"endOffset\""
        : "content, updated_at AS \"updatedAt\"";
    return jdbc.queryForList("SELECT id, resource_id AS \"resourceId\","
        + " file_version AS \"fileVersion\","
        + " paragraph_index AS \"paragraphIndex\", created_at AS \"createdAt\", " + fields
        + " FROM " + table(highlight)
        + " WHERE learner_id=? AND resource_id=? ORDER BY created_at,id",
        owner, resourceId);
  }

  /** Validates actual content anchors before persisting a private mark. */
  @Transactional
  public Map<String, Object> create(UUID userId, UUID resourceId, Mark request, boolean highlight) {
    UUID owner = learner(userId);
    var document = content.content(resourceId);
    @SuppressWarnings("unchecked")
    List<String> paragraphs = (List<String>) document.get("paragraphs");
    if (request.fileVersion() == null || !request.fileVersion().equals(document.get("version"))) {
      throw new BusinessException("Reload the current resource version before saving.",
          HttpStatus.CONFLICT, "RESOURCE_VERSION_CHANGED");
    }
    if (request.paragraphIndex() == null || request.paragraphIndex() < 0
        || request.paragraphIndex() >= paragraphs.size()) {
      throw invalid();
    }
    UUID id = UUID.randomUUID();
    if (highlight) {
      if (request.startOffset() == null || request.endOffset() == null || request.startOffset() < 0
          || request.endOffset() <= request.startOffset()
          || request.endOffset() > paragraphs.get(request.paragraphIndex()).length()) {
        throw invalid();
      }
      jdbc.update("""
          INSERT INTO highlights (id, learner_id, resource_id, file_version, paragraph_index,
            start_offset, end_offset) VALUES (?,?,?,?,?,?,?)
          """, id, owner, resourceId, request.fileVersion(), request.paragraphIndex(),
          request.startOffset(), request.endOffset());
    } else {
      validateNote(request.content());
      jdbc.update("""
          INSERT INTO resource_annotations
            (id, learner_id, resource_id, file_version, paragraph_index, content)
            VALUES (?,?,?,?,?,?)
          """, id, owner, resourceId, request.fileVersion(), request.paragraphIndex(),
          request.content());
    }
    return Map.of("id", id);
  }

  /** Deletes only an item owned by this learner. */
  @Transactional
  public void remove(UUID userId, UUID id, boolean highlight) {
    if (jdbc.update("DELETE FROM " + table(highlight) + " WHERE id=? AND learner_id=?",
        id, learner(userId)) != 1) {
      throw new ResourceNotFoundException("No saved item exists for this learner.");
    }
  }

  /** Changes only the current learner's private annotation text. */
  @Transactional
  public void updateNote(UUID userId, UUID id, String text) {
    validateNote(text);
    if (jdbc.update("UPDATE resource_annotations SET content=?, updated_at=now()"
        + " WHERE id=? AND learner_id=?",
        text, id, learner(userId)) != 1) {
      throw new ResourceNotFoundException("No annotation exists for this learner.");
    }
  }

  private static void validateNote(String text) {
    if (text == null || text.isBlank() || text.length() > 4000) {
      throw invalid();
    }
  }

  private static BusinessException invalid() {
    return new BusinessException("Choose a valid selection or note (up to 4000 characters).",
        HttpStatus.BAD_REQUEST, "INVALID_READER_INPUT");
  }
}

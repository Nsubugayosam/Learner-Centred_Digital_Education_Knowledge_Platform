package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.library.exception.BusinessException;
import com.nilechainlabs.knowledge.library.exception.ResourceNotFoundException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/** SR-LIB-003/008: published content and versioned metadata, never progress interpretation. */
@Service
public class ResourceContentService {
  private final JdbcTemplate jdbc;
  private final LibraryObjectStore store;

  public ResourceContentService(JdbcTemplate jdbc, LibraryObjectStore store) {
    this.jdbc = jdbc;
    this.store = store;
  }

  /** Returns file metadata without revealing credentials or object-storage keys. */
  public Map<String, Object> metadata(UUID id) {
    var rows = jdbc.queryForList("""
        SELECT f.version, f.mime_type AS "mimeType", f.file_size AS "fileSize", f.checksum,
          b.author, b.publisher, e.edition_number AS "editionNumber", e.isbn
        FROM resource_files f JOIN resources r ON r.id=f.resource_id
        LEFT JOIN books b ON b.resource_id=r.id
        LEFT JOIN editions e ON e.book_id=b.id AND e.edition_number=f.version
        WHERE r.id=? AND r.status='PUBLISHED'
          AND r.access_classification IN ('PUBLIC','AUTHENTICATED')
        ORDER BY f.version DESC LIMIT 1
        """, id);
    if (rows.isEmpty()) {
      throw new ResourceNotFoundException("Published resource content is not available.");
    }
    return rows.getFirst();
  }

  /** Checks the stored checksum before returning the current published text version. */
  public Map<String, Object> content(UUID id) {
    Map<String, Object> metadata = metadata(id);
    int version = ((Number) metadata.get("version")).intValue();
    String key = jdbc.queryForObject(
        "SELECT storage_key FROM resource_files WHERE resource_id=? AND version=?",
        String.class, id, version);
    byte[] bytes = store.read(key);
    if (!sha256(bytes).equals(metadata.get("checksum"))) {
      throw new BusinessException("Resource content integrity check failed.",
          HttpStatus.SERVICE_UNAVAILABLE, "CONTENT_UNAVAILABLE");
    }
    return Map.of("resourceId", id, "version", version, "paragraphs",
        List.of(new String(bytes, StandardCharsets.UTF_8).strip().split("\\R\\s*\\R")));
  }

  /** Computes the immutable file identity recorded alongside its storage reference. */
  public static String sha256(byte[] bytes) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    } catch (Exception exception) {
      throw new IllegalStateException("SHA-256 unavailable", exception);
    }
  }
}

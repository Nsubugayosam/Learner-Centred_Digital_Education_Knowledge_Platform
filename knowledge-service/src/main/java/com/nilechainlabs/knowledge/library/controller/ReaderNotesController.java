package com.nilechainlabs.knowledge.library.controller;

import com.nilechainlabs.knowledge.library.service.ReaderNotesService;
import com.nilechainlabs.knowledge.library.service.ReaderNotesService.Mark;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The caller cannot supply or override the owner of a highlight or annotation. */
@RestController
@RequestMapping("/api/v1/library")
public class ReaderNotesController {
  private final ReaderNotesService notes;

  public ReaderNotesController(ReaderNotesService notes) {
    this.notes = notes;
  }

  private UUID user(JwtAuthenticationToken auth) {
    return UUID.fromString(auth.getToken().getClaimAsString("userId"));
  }

  @GetMapping("/resources/{id}/highlights")
  public List<Map<String, Object>> highlights(JwtAuthenticationToken auth, @PathVariable UUID id) {
    return notes.list(user(auth), id, true);
  }

  @GetMapping("/resources/{id}/annotations")
  public List<Map<String, Object>> annotations(JwtAuthenticationToken auth, @PathVariable UUID id) {
    return notes.list(user(auth), id, false);
  }

  @PostMapping("/resources/{id}/highlights")
  public ResponseEntity<Map<String, Object>> highlight(JwtAuthenticationToken auth,
      @PathVariable UUID id, @RequestBody Mark mark) {
    return ResponseEntity.status(201).body(notes.create(user(auth), id, mark, true));
  }

  @PostMapping("/resources/{id}/annotations")
  public ResponseEntity<Map<String, Object>> annotate(JwtAuthenticationToken auth,
      @PathVariable UUID id, @RequestBody Mark mark) {
    return ResponseEntity.status(201).body(notes.create(user(auth), id, mark, false));
  }

  @DeleteMapping("/highlights/{id}")
  public ResponseEntity<Void> removeHighlight(JwtAuthenticationToken auth, @PathVariable UUID id) {
    notes.remove(user(auth), id, true);
    return ResponseEntity.noContent().build();
  }

  @DeleteMapping("/annotations/{id}")
  public ResponseEntity<Void> removeNote(JwtAuthenticationToken auth, @PathVariable UUID id) {
    notes.remove(user(auth), id, false);
    return ResponseEntity.noContent().build();
  }

  @PutMapping("/annotations/{id}")
  public ResponseEntity<Void> updateNote(JwtAuthenticationToken auth, @PathVariable UUID id,
      @RequestBody Mark mark) {
    notes.updateNote(user(auth), id, mark.content());
    return ResponseEntity.noContent().build();
  }
}

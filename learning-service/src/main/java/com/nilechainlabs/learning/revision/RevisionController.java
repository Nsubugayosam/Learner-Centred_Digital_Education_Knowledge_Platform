package com.nilechainlabs.learning.revision;

import static com.nilechainlabs.learning.security.UserIdentity.userId;

import com.nilechainlabs.learning.practice.PracticeModels;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** API design section 20: schedule/list/complete personal revision. */
@RestController
@RequestMapping("/api/v1/learning/revision")
public class RevisionController {
  private final RevisionService revisions;

  public RevisionController(RevisionService revisions) {
    this.revisions = revisions;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public RevisionService.Revision schedule(JwtAuthenticationToken auth,
      @Valid @RequestBody RevisionService.Request request) {
    return revisions.schedule(userId(auth), request);
  }

  @GetMapping
  public List<RevisionService.Revision> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return revisions.list(userId(auth), limit, offset);
  }

  @PostMapping("/{id}/complete")
  public RevisionService.Revision complete(JwtAuthenticationToken auth, @PathVariable UUID id,
      @RequestBody(required = false) PracticeModels.Command command) {
    return revisions.complete(userId(auth), id);
  }
}

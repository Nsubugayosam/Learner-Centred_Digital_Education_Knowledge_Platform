package com.nilechainlabs.learning.assessment.question;

import com.nilechainlabs.learning.security.UserIdentity;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The documented question API initially exposes only permission-gated private draft authoring. */
@RestController
@RequestMapping("/api/v1/assessments/questions")
public class QuestionController {
  private final QuestionService questions;

  public QuestionController(QuestionService questions) {
    this.questions = questions;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public QuestionModels.Draft create(JwtAuthenticationToken auth,
      @Valid @RequestBody QuestionModels.Create request) {
    return questions.create(UserIdentity.userId(auth), request);
  }

  @GetMapping
  public List<QuestionModels.Draft> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    return questions.list(UserIdentity.userId(auth), limit, offset);
  }
}

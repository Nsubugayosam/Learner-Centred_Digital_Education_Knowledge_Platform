package com.nilechainlabs.learning.assessment.questionbank;

import com.nilechainlabs.learning.assessment.question.QuestionModels;
import com.nilechainlabs.learning.security.UserIdentity;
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

/** Reuses ASSESSMENT:CREATE: grouping existing private drafts is part of the authoring workflow. */
@RestController
@RequestMapping("/api/v1/assessments/question-banks")
public class QuestionBankController {
  private final QuestionBankService banks;

  public QuestionBankController(QuestionBankService banks) {
    this.banks = banks;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public QuestionBankModels.Bank create(JwtAuthenticationToken auth,
      @Valid @RequestBody QuestionBankModels.Create request) {
    return banks.create(UserIdentity.userId(auth), request);
  }

  @GetMapping
  public List<QuestionBankModels.Bank> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return banks.list(UserIdentity.userId(auth), limit, offset);
  }

  @PostMapping("/{bankId}/questions")
  @ResponseStatus(HttpStatus.CREATED)
  public void addQuestion(JwtAuthenticationToken auth, @PathVariable UUID bankId,
      @Valid @RequestBody QuestionBankModels.AddQuestion request) {
    banks.addQuestion(UserIdentity.userId(auth), bankId, request);
  }

  @GetMapping("/{bankId}/questions")
  public List<QuestionModels.Draft> listQuestions(JwtAuthenticationToken auth,
      @PathVariable UUID bankId, @RequestParam(defaultValue = "20") int limit,
      @RequestParam(defaultValue = "0") int offset) {
    return banks.listQuestions(UserIdentity.userId(auth), bankId, limit, offset);
  }
}

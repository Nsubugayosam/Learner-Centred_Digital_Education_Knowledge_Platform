package com.nilechainlabs.organisation.school;

import com.nilechainlabs.organisation.school.SchoolModels.AssignRequest;
import com.nilechainlabs.organisation.school.SchoolModels.Assignment;
import com.nilechainlabs.organisation.school.SchoolModels.CreateClassRequest;
import com.nilechainlabs.organisation.school.SchoolModels.EnrolRequest;
import com.nilechainlabs.organisation.school.SchoolModels.Enrolment;
import com.nilechainlabs.organisation.school.SchoolModels.SchoolClass;
import com.nilechainlabs.organisation.security.UserIdentity;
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

/** School structure API (docs/platform/08 section 14, plus the create and assign routes). */
@RestController
@RequestMapping("/api/v1/organisations/{organisationId}")
public class SchoolController {
  private final SchoolService service;

  public SchoolController(SchoolService service) {
    this.service = service;
  }

  /** Admin creates a class. */
  @PostMapping("/classes")
  @ResponseStatus(HttpStatus.CREATED)
  public SchoolClass createClass(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CreateClassRequest request) {
    return service.createClass(UserIdentity.userId(auth), organisationId, request);
  }

  /** Classes the caller may see. */
  @GetMapping("/classes")
  public List<SchoolClass> classes(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listClasses(UserIdentity.userId(auth), organisationId);
  }

  /** Admin enrols an accepted learner member into a class. */
  @PostMapping("/enrolments")
  @ResponseStatus(HttpStatus.CREATED)
  public Enrolment enrol(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody EnrolRequest request) {
    return service.enrol(UserIdentity.userId(auth), organisationId, request);
  }

  /** Enrolments the caller may see, optionally for one class. */
  @GetMapping("/enrolments")
  public List<Enrolment> enrolments(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId, @RequestParam(required = false) UUID classId) {
    return service.listEnrolments(UserIdentity.userId(auth), organisationId, classId);
  }

  /** Admin assigns an accepted educator member to teach a subject to a class. */
  @PostMapping("/educator-assignments")
  @ResponseStatus(HttpStatus.CREATED)
  public Assignment assign(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody AssignRequest request) {
    return service.assign(UserIdentity.userId(auth), organisationId, request);
  }

  /** Assignments the caller may see. */
  @GetMapping("/educator-assignments")
  public List<Assignment> assignments(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listAssignments(UserIdentity.userId(auth), organisationId);
  }
}

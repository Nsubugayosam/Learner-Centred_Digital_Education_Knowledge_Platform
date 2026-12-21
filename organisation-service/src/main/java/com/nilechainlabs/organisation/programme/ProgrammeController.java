package com.nilechainlabs.organisation.programme;

import com.nilechainlabs.organisation.programme.ProgrammeModels.Cohort;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortAssignRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortAssignment;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortEnrolRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CohortEnrolment;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CreateCohortRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.CreateProgrammeRequest;
import com.nilechainlabs.organisation.programme.ProgrammeModels.Programme;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Programme and cohort routes (CHG-052); the API design names no paths for them yet. */
@RestController
@RequestMapping("/api/v1/organisations/{organisationId}")
public class ProgrammeController {
  private final ProgrammeService service;

  public ProgrammeController(ProgrammeService service) {
    this.service = service;
  }

  /** Admin creates a programme. */
  @PostMapping("/programmes")
  @ResponseStatus(HttpStatus.CREATED)
  public Programme createProgramme(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CreateProgrammeRequest request) {
    return service.createProgramme(UserIdentity.userId(auth), organisationId, request);
  }

  /** The organisation's programmes. */
  @GetMapping("/programmes")
  public List<Programme> programmes(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listProgrammes(UserIdentity.userId(auth), organisationId);
  }

  /** Admin adds a cohort to a programme. */
  @PostMapping("/cohorts")
  @ResponseStatus(HttpStatus.CREATED)
  public Cohort createCohort(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CreateCohortRequest request) {
    return service.createCohort(UserIdentity.userId(auth), organisationId, request);
  }

  /** Cohorts the caller may see. */
  @GetMapping("/cohorts")
  public List<Cohort> cohorts(JwtAuthenticationToken auth, @PathVariable UUID organisationId) {
    return service.listCohorts(UserIdentity.userId(auth), organisationId);
  }

  /** Admin places an accepted learner member into a cohort. */
  @PostMapping("/cohort-enrolments")
  @ResponseStatus(HttpStatus.CREATED)
  public CohortEnrolment enrol(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CohortEnrolRequest request) {
    return service.enrol(UserIdentity.userId(auth), organisationId, request);
  }

  /** Cohort places the caller may see. */
  @GetMapping("/cohort-enrolments")
  public List<CohortEnrolment> enrolments(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listEnrolments(UserIdentity.userId(auth), organisationId);
  }

  /** Admin assigns an accepted educator member to teach a subject to a cohort. */
  @PostMapping("/cohort-assignments")
  @ResponseStatus(HttpStatus.CREATED)
  public CohortAssignment assign(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CohortAssignRequest request) {
    return service.assign(UserIdentity.userId(auth), organisationId, request);
  }

  /** Cohort assignments the caller may see. */
  @GetMapping("/cohort-assignments")
  public List<CohortAssignment> assignments(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listAssignments(UserIdentity.userId(auth), organisationId);
  }
}

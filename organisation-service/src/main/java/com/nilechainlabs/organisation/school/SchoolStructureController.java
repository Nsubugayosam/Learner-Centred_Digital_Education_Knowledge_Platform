package com.nilechainlabs.organisation.school;

import com.nilechainlabs.organisation.school.SchoolModels.AcademicYear;
import com.nilechainlabs.organisation.school.SchoolModels.CreateAcademicYearRequest;
import com.nilechainlabs.organisation.school.SchoolModels.CreateOfferingRequest;
import com.nilechainlabs.organisation.school.SchoolModels.CreateStreamRequest;
import com.nilechainlabs.organisation.school.SchoolModels.Stream;
import com.nilechainlabs.organisation.school.SchoolModels.SubjectOffering;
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

/** Documented GET routes of docs/platform/08 section 14, plus the admin create routes. */
@RestController
@RequestMapping("/api/v1/organisations/{organisationId}")
public class SchoolStructureController {
  private final SchoolStructureService service;

  public SchoolStructureController(SchoolStructureService service) {
    this.service = service;
  }

  /** Admin adds an academic year. */
  @PostMapping("/academic-years")
  @ResponseStatus(HttpStatus.CREATED)
  public AcademicYear createYear(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CreateAcademicYearRequest request) {
    return service.createYear(UserIdentity.userId(auth), organisationId, request);
  }

  /** The school's academic years. */
  @GetMapping("/academic-years")
  public List<AcademicYear> years(JwtAuthenticationToken auth, @PathVariable UUID organisationId) {
    return service.listYears(UserIdentity.userId(auth), organisationId);
  }

  /** Admin adds a stream to a class. */
  @PostMapping("/streams")
  @ResponseStatus(HttpStatus.CREATED)
  public Stream createStream(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestBody CreateStreamRequest request) {
    return service.createStream(UserIdentity.userId(auth), organisationId, request);
  }

  /** Streams of the classes the caller may see. */
  @GetMapping("/streams")
  public List<Stream> streams(JwtAuthenticationToken auth, @PathVariable UUID organisationId,
      @RequestParam(required = false) UUID classId) {
    return service.listStreams(UserIdentity.userId(auth), organisationId, classId);
  }

  /** Admin records a subject the school offers. */
  @PostMapping("/subject-offerings")
  @ResponseStatus(HttpStatus.CREATED)
  public SubjectOffering createOffering(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId, @RequestBody CreateOfferingRequest request) {
    return service.createOffering(UserIdentity.userId(auth), organisationId, request);
  }

  /** Subjects the school offers. */
  @GetMapping("/subject-offerings")
  public List<SubjectOffering> offerings(JwtAuthenticationToken auth,
      @PathVariable UUID organisationId) {
    return service.listOfferings(UserIdentity.userId(auth), organisationId);
  }
}

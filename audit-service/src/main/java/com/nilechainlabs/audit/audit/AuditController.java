package com.nilechainlabs.audit.audit;

import com.nilechainlabs.audit.audit.AuditService.AuditRecord;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** docs/platform/08 section 25: read-only and highly restricted; there is no write route. */
@RestController
@RequestMapping("/api/v1/audit/events")
public class AuditController {
  private final AuditService service;

  public AuditController(AuditService service) {
    this.service = service;
  }

  /** Newest records first, with optional narrowing. */
  @GetMapping
  public List<AuditRecord> search(@RequestParam(required = false) String category,
      @RequestParam(required = false) String eventType,
      @RequestParam(required = false) String targetId,
      @RequestParam(required = false) UUID organisationId,
      @RequestParam(required = false) String fromDate,
      @RequestParam(required = false) String toDate,
      @RequestParam(defaultValue = "50") int limit, @RequestParam(defaultValue = "0") int offset) {
    return service.search(category, eventType, targetId, organisationId,
        fromDate, toDate, limit, offset);
  }

  /** One record. */
  @GetMapping("/{auditEventId}")
  public AuditRecord get(@PathVariable UUID auditEventId) {
    return service.get(auditEventId);
  }
}

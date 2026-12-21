package com.nilechainlabs.organisation.coaching;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Turns elapsed end dates into explicit CoachRelationshipEnded facts consumers can act on. */
@Component
public class CoachingExpiryScheduler {
  private final CoachingService service;

  public CoachingExpiryScheduler(CoachingService service) {
    this.service = service;
  }

  /** Runs frequently; each run is idempotent and bounded. */
  @Scheduled(fixedDelayString = "${organisation.coaching.expiry-interval-ms:60000}")
  public void expire() {
    service.expireDue();
  }
}

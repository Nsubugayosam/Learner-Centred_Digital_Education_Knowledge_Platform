package com.nilechainlabs.organisation.kafka;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Calls a separate transactional publisher so each claimed row commits independently. */
@Component
@ConditionalOnProperty(name = "app.outbox.scheduling-enabled", havingValue = "true",
    matchIfMissing = true)
public class OutboxScheduler {
  private final OutboxPublisher publisher;

  /** Invokes the transactional publisher through its service proxy. */
  public OutboxScheduler(OutboxPublisher publisher) {
    this.publisher = publisher;
  }

  /** Drains a bounded batch of eligible rows without coupling their transactions. */
  @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:1000}")
  public void publishPending() {
    for (int count = 0; count < 20 && publisher.publishNext(); count++) {
      // Each iteration is a separate transaction through the publisher proxy.
    }
  }
}

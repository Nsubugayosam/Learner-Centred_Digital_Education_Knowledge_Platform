package com.nilechainlabs.audit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Audit keeps durable accountability records of selected facts from other domains. */
@SpringBootApplication
@EnableScheduling
public class AuditServiceApplication {
  /** Starts the independently owned Audit application. */
  public static void main(String[] args) {
    SpringApplication.run(AuditServiceApplication.class, args);
  }
}

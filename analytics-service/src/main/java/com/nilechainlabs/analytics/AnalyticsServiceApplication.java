package com.nilechainlabs.analytics;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Analytics derives reporting views from other domains' facts; it is never authoritative. */
@SpringBootApplication
@EnableScheduling
public class AnalyticsServiceApplication {
  /** Starts the independently owned Analytics application. */
  public static void main(String[] args) {
    SpringApplication.run(AnalyticsServiceApplication.class, args);
  }
}

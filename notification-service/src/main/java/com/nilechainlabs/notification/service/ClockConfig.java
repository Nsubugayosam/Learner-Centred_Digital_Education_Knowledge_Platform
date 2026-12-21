package com.nilechainlabs.notification.service;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** One injectable time source so expiry is testable. */
@Configuration
public class ClockConfig {
  /** UTC wall clock for production. */
  @Bean
  public Clock clock() {
    return Clock.systemUTC();
  }
}

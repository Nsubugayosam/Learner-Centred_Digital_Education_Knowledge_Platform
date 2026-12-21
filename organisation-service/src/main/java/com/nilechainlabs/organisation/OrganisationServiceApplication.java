package com.nilechainlabs.organisation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Organisation owns coaching relationships and, later, organisations and memberships. */
@SpringBootApplication
@EnableScheduling
public class OrganisationServiceApplication {
  /** Starts the independently owned Organisation application. */
  public static void main(String[] args) {
    SpringApplication.run(OrganisationServiceApplication.class, args);
  }
}

package com.nilechainlabs.laboratory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Laboratory owns experiments, scientific models, simulation and practical evidence. */
@SpringBootApplication
@EnableScheduling
public class LaboratoryServiceApplication {
  /** Starts the independently owned Laboratory application. */
  public static void main(String[] args) {
    SpringApplication.run(LaboratoryServiceApplication.class, args);
  }
}

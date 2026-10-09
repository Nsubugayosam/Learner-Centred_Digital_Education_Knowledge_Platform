package com.nilechainlabs.learning;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Learning owns goals, activities, practice and revision (SR-LNG-001). */
@SpringBootApplication
@EnableScheduling
public class LearningServiceApplication {
  /** Starts the independently owned Learning application. */
  public static void main(String[] args) {
    SpringApplication.run(LearningServiceApplication.class, args);
  }
}

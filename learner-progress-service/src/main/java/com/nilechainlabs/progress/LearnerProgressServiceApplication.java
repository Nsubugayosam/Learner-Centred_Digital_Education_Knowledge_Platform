package com.nilechainlabs.progress;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Learner Progress owns evidence interpretation; it never derives mastery directly. */
@SpringBootApplication
public class LearnerProgressServiceApplication {
  /** Starts the independently owned Learner Progress application. */
  public static void main(String[] args) {
    SpringApplication.run(LearnerProgressServiceApplication.class, args);
  }
}

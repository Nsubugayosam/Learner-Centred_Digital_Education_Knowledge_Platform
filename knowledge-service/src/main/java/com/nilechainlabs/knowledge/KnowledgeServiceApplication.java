package com.nilechainlabs.knowledge;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** One deployment, with independently owned Curriculum and Library modules. */
@SpringBootApplication
@EnableScheduling
public class KnowledgeServiceApplication {
  public static void main(String[] args) {
    SpringApplication.run(KnowledgeServiceApplication.class, args);
  }
}

package com.nilechainlabs.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Notification turns other domains' facts into in-app notifications; it owns no trigger. */
@SpringBootApplication
@EnableScheduling
public class NotificationServiceApplication {
  /** Starts the independently owned Notification application. */
  public static void main(String[] args) {
    SpringApplication.run(NotificationServiceApplication.class, args);
  }
}

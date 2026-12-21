package com.nilechainlabs.notification.notification;

import com.nilechainlabs.notification.notification.NotificationService.Notification;
import com.nilechainlabs.notification.notification.NotificationService.Preference;
import com.nilechainlabs.notification.security.UserIdentity;
import com.nilechainlabs.notification.web.NotificationRequestException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** docs/platform/08 section 25: a user's own notifications and preferences. */
@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
  private final NotificationService service;

  public NotificationController(NotificationService service) {
    this.service = service;
  }

  /** The caller's notifications, newest first. */
  @GetMapping
  public List<Notification> list(JwtAuthenticationToken auth,
      @RequestParam(defaultValue = "false") boolean unreadOnly,
      @RequestParam(defaultValue = "20") int limit, @RequestParam(defaultValue = "0") int offset) {
    return service.list(UserIdentity.userId(auth), unreadOnly, limit, offset);
  }

  /** Marks one of the caller's notifications read: the only supported change. */
  @PatchMapping("/{notificationId}")
  public Notification update(JwtAuthenticationToken auth, @PathVariable UUID notificationId,
      @RequestBody Map<String, String> change) {
    if (change == null || change.size() != 1 || !"READ".equals(change.get("status"))) {
      throw new NotificationRequestException(400, "INVALID_CHANGE",
          "Only {\"status\":\"READ\"} is supported");
    }
    return service.markRead(UserIdentity.userId(auth), notificationId);
  }

  /** The caller's per-type settings. */
  @GetMapping("/preferences")
  public List<Preference> preferences(JwtAuthenticationToken auth) {
    return service.preferences(UserIdentity.userId(auth));
  }

  /** Switches types on or off, e.g. {"RESULT_PUBLISHED": false}. */
  @PatchMapping("/preferences")
  public List<Preference> updatePreferences(JwtAuthenticationToken auth,
      @RequestBody Map<String, Boolean> changes) {
    return service.updatePreferences(UserIdentity.userId(auth), changes);
  }
}

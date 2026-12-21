package com.nilechainlabs.authentication.events;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.Instant;
import java.util.UUID;

@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class RoleUpdatedEvent {
    private UUID roleId;
    private String roleName;
    private String changedBy;
    private boolean permissionsChanged;
    private Instant changedAt;
}

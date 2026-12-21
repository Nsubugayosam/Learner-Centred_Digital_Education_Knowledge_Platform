package com.nilechainlabs.authentication.events;

import java.time.Instant;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class RoleDeletedEvent {
    private UUID roleId;
    private String roleName;
    private String reason;
    private String deletedBy;
    private Instant deletedAt;
}

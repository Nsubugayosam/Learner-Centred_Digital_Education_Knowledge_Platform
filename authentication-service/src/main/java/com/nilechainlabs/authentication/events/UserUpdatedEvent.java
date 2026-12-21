package com.nilechainlabs.authentication.events;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** Records which account fields changed without publishing their private values. */
@Getter @Builder @NoArgsConstructor @AllArgsConstructor
public class UserUpdatedEvent {
    private UUID userId;
    private String changedBy;
    private List<String> changedFields;
    private Instant changedAt;
}

package com.nilechainlabs.knowledge.library.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A local read-model of learner-service's {@code LearnerCreated} events — see this entity's
 * owning migration (V2__reading.sql) and {@link com.nilechainlabs.knowledge.library.kafka.LearnerProjectionConsumer}
 * for the full rationale. Resolves "which learner is the authenticated user" without a
 * synchronous call to learner-service.
 */
@Entity
@Table(name = "learner_projections")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class learner_projections {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(name = "learner_id", nullable = false)
    private UUID learnerId;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}

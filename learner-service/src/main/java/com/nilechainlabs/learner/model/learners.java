package com.nilechainlabs.learner.model;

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
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.annotations.UuidGenerator;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * The Learner Profile — deliberately separate from Authentication's {@code users} table
 * (AGENTS.md §7-9: {@code User != Learner}). {@code userId} is an external logical reference to
 * Authentication, not a database foreign key (AGENTS.md §27) — Authentication and Learner own
 * separate schemas and must stay independently deployable.
 *
 * <p>Per docs/platform/07-data-architecture-database-design.md §17: a learner can exist with no
 * organisation/school/tutor relationship at all — this entity carries nothing that would require
 * one, and nothing from Learner Progress's domain (mastery_score, learning_gap, concept_strength —
 * §20 explicitly excludes those from this schema).
 */
@Entity
@Table(name = "learners")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class learners {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    /** External reference to authentication-service's {@code users.id} — no database FK. */
    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false)
    private String status;

    @Column(name = "education_level_reference")
    private String educationLevelReference;

    @Column(name = "preferred_language", nullable = false)
    private String preferredLanguage;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

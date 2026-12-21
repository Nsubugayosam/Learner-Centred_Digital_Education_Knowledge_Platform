package com.nilechainlabs.knowledge.curriculum.model;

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
 * docs/platform/07-data-architecture-database-design.md §40: a self-referencing
 * {@code parentConceptId} models the Subject → Topic → Concept hierarchy without a rigid separate
 * Topic entity, per the doc's own note that "the implementation must support frameworks that do
 * not follow one fixed tree." A top-level concept (a "Topic", conceptually) has
 * {@code parentConceptId == null}.
 */
@Entity
@Table(name = "concepts")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class concepts {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "subject_id", nullable = false)
    private UUID subjectId;

    @Column(name = "parent_concept_id")
    private UUID parentConceptId;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(nullable = false)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

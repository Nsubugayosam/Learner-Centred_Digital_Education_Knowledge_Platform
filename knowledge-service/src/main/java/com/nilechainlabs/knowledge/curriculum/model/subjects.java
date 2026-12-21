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
 * docs/platform/07-data-architecture-database-design.md §39 Subject Entity. {@code curriculumId}
 * is nullable in this first slice — no {@code CurriculumFramework} entity exists yet (NOT_STARTED,
 * recorded in the Phase 1 phase note), so a subject isn't forced to belong to one prematurely.
 */
@Entity
@Table(name = "subjects")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class subjects {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "curriculum_id")
    private UUID curriculumId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String status;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}

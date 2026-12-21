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
 * docs/platform/07-data-architecture-database-design.md §50 Resource Curriculum Mapping.
 * {@code conceptId} is an external logical reference to Curriculum module's {@code concepts.id}
 * — no cross-schema FK (AGENTS.md §27). {@code resourceId} IS a real FK since it references this
 * same service's own {@code resources} table.
 */
@Entity
@Table(name = "resource_curriculum_mappings")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class resource_curriculum_mappings {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    @Column(name = "concept_id", nullable = false)
    private UUID conceptId;

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;
}

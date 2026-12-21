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
import org.hibernate.annotations.UuidGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** docs/platform/07-data-architecture-database-design.md §51. "Reading completion does not imply
 *  understanding" — this entity never writes to Learner Progress's domain (AGENTS.md §13-14). */
@Entity
@Table(name = "reader_states")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class reader_states {

    @Id
    @GeneratedValue
    @UuidGenerator
    private UUID id;

    @Column(name = "learner_id", nullable = false)
    private UUID learnerId;

    @Column(name = "resource_id", nullable = false)
    private UUID resourceId;

    private String position;

    @Column(name = "percentage_complete", nullable = false)
    private BigDecimal percentageComplete;

    @Column(name = "last_opened_at", nullable = false)
    private LocalDateTime lastOpenedAt;
}

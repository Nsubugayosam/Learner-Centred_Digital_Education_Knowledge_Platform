package com.nilechainlabs.knowledge.library.repository;

import com.nilechainlabs.knowledge.library.model.learner_projections;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface learner_projections_repository extends JpaRepository<learner_projections, UUID> {

    Optional<learner_projections> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}

package com.nilechainlabs.learner.repository;

import com.nilechainlabs.learner.model.learners;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface learners_repository extends JpaRepository<learners, UUID> {

    Optional<learners> findByUserId(UUID userId);

    boolean existsByUserId(UUID userId);
}

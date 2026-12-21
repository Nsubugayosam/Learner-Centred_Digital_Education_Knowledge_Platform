package com.nilechainlabs.knowledge.library.repository;

import com.nilechainlabs.knowledge.library.model.reader_states;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface reader_states_repository extends JpaRepository<reader_states, UUID> {

    Optional<reader_states> findByLearnerIdAndResourceId(UUID learnerId, UUID resourceId);
}

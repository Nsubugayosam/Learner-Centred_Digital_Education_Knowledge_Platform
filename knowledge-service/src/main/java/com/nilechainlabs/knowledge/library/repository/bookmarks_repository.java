package com.nilechainlabs.knowledge.library.repository;

import com.nilechainlabs.knowledge.library.model.bookmarks;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface bookmarks_repository extends JpaRepository<bookmarks, UUID> {

    List<bookmarks> findByLearnerId(UUID learnerId);

    Optional<bookmarks> findByIdAndLearnerId(UUID id, UUID learnerId);
}

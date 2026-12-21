package com.nilechainlabs.knowledge.curriculum.repository;

import com.nilechainlabs.knowledge.curriculum.model.concepts;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface concepts_repository extends JpaRepository<concepts, UUID> {

    List<concepts> findBySubjectIdAndParentConceptIdIsNull(UUID subjectId);

    List<concepts> findByParentConceptId(UUID parentConceptId);
}

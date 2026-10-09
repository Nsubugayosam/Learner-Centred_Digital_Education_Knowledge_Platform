package com.nilechainlabs.library.repository;

import com.nilechainlabs.library.model.resource_curriculum_mappings;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface resource_curriculum_mappings_repository extends JpaRepository<resource_curriculum_mappings, UUID> {

    List<resource_curriculum_mappings> findByConceptId(UUID conceptId);
}

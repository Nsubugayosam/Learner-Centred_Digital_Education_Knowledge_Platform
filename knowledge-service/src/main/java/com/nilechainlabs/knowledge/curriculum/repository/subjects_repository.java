package com.nilechainlabs.knowledge.curriculum.repository;

import com.nilechainlabs.knowledge.curriculum.model.subjects;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface subjects_repository extends JpaRepository<subjects, UUID> {

    List<subjects> findByStatus(String status);
}

package com.nilechainlabs.knowledge.library.repository;

import com.nilechainlabs.knowledge.library.model.resources;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface resources_repository extends JpaRepository<resources, UUID> {
}

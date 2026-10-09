package com.nilechainlabs.library.service;

import com.nilechainlabs.library.dto.ResourceResponse;
import com.nilechainlabs.library.exception.ResourceNotFoundException;
import com.nilechainlabs.library.model.resource_curriculum_mappings;
import com.nilechainlabs.library.model.resources;
import com.nilechainlabs.library.repository.resource_curriculum_mappings_repository;
import com.nilechainlabs.library.repository.resources_repository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Read-only in this first slice — "discover a resource" (AGENTS.md §96). {@code conceptId} is
 * curriculum-service's external logical identifier (no cross-schema FK, AGENTS.md §27) — this
 * service trusts the caller to pass a real concept id; it does not call curriculum-service to
 * validate it exists, since that would introduce a synchronous cross-service dependency for a
 * simple lookup (AGENTS.md §29 avoid distributed REST chains for normal domain coordination).
 */
@Service
@RequiredArgsConstructor
public class LibraryService {

    private final resources_repository resourcesRepository;
    private final resource_curriculum_mappings_repository mappingsRepository;

    public List<ResourceResponse> findByConceptId(UUID conceptId) {
        List<resource_curriculum_mappings> mappings = mappingsRepository.findByConceptId(conceptId);
        List<UUID> resourceIds = mappings.stream().map(resource_curriculum_mappings::getResourceId).toList();
        return resourcesRepository.findAllById(resourceIds).stream()
                .filter(this::isReadable)
                .map(this::toResponse)
                .toList();
    }

    public ResourceResponse getResource(UUID resourceId) {
        resources resource = resourcesRepository.findById(resourceId)
                .filter(this::isReadable)
                .orElseThrow(() -> new ResourceNotFoundException("No resource exists with id " + resourceId));
        return toResponse(resource);
    }

    private boolean isReadable(resources resource) {
        return "PUBLISHED".equals(resource.getStatus())
                && ("PUBLIC".equals(resource.getAccessClassification())
                    || "AUTHENTICATED".equals(resource.getAccessClassification()));
    }

    private ResourceResponse toResponse(resources resource) {
        return ResourceResponse.builder()
                .id(resource.getId())
                .resourceType(resource.getResourceType())
                .title(resource.getTitle())
                .description(resource.getDescription())
                .status(resource.getStatus())
                .language(resource.getLanguage())
                .accessClassification(resource.getAccessClassification())
                .build();
    }
}

package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.kafka.KnowledgeEventWriter;
import com.nilechainlabs.knowledge.library.dto.ResourceCreateRequest;
import com.nilechainlabs.knowledge.library.dto.ResourceResponse;
import com.nilechainlabs.knowledge.library.dto.ResourceUpdateRequest;
import com.nilechainlabs.knowledge.library.exception.ConflictException;
import com.nilechainlabs.knowledge.library.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.library.exception.ValidationException;
import com.nilechainlabs.knowledge.library.model.resource_curriculum_mappings;
import com.nilechainlabs.knowledge.library.model.resources;
import com.nilechainlabs.knowledge.library.repository.resource_curriculum_mappings_repository;
import com.nilechainlabs.knowledge.library.repository.resources_repository;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Discovery (AGENTS.md §96) plus the minimal DRAFT -&gt; PUBLISHED authoring lifecycle a real
 * {@code ResourcePublished} event requires (see the Phase 5 phase note). {@code conceptId} is a
 * stable Curriculum identifier referenced only as an external logical ID, never a cross-schema
 * foreign key (AGENTS.md §27).
 */
@Service
@RequiredArgsConstructor
public class LibraryService {

    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private final resources_repository resourcesRepository;
    private final resource_curriculum_mappings_repository mappingsRepository;
    private final KnowledgeEventWriter events;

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

    /** Creates a new DRAFT resource, optionally mapped to a Curriculum concept immediately so it
     *  is discoverable once published. No event fires yet — only {@link #publishResource} does. */
    @Transactional
    public ResourceResponse createResource(ResourceCreateRequest request) {
        if (request.title() == null || request.title().isBlank()) {
            throw new ValidationException("title is required.");
        }
        if (request.resourceType() == null || request.resourceType().isBlank()) {
            throw new ValidationException("resourceType is required.");
        }
        if (request.language() == null || request.language().isBlank()) {
            throw new ValidationException("language is required.");
        }
        if (!"PUBLIC".equals(request.accessClassification())
                && !"AUTHENTICATED".equals(request.accessClassification())) {
            throw new ValidationException("accessClassification must be PUBLIC or AUTHENTICATED.");
        }
        resources saved = resourcesRepository.save(resources.builder()
                .resourceType(request.resourceType())
                .title(request.title())
                .description(request.description())
                .status(STATUS_DRAFT)
                .language(request.language())
                .accessClassification(request.accessClassification())
                .build());
        if (request.conceptId() != null) {
            mappingsRepository.save(resource_curriculum_mappings.builder()
                    .resourceId(saved.getId())
                    .conceptId(request.conceptId())
                    .build());
        }
        return toResponse(saved);
    }

    /** Edits are only permitted while the resource has not yet been published — see
     *  {@code ResourceUpdateRequest}'s rationale. */
    @Transactional
    public ResourceResponse updateResource(UUID resourceId, ResourceUpdateRequest request) {
        resources resource = findAny(resourceId);
        if (!STATUS_DRAFT.equals(resource.getStatus())) {
            throw new ConflictException("Only a DRAFT resource may be edited.");
        }
        if (request.title() != null) {
            if (request.title().isBlank()) {
                throw new ValidationException("title must not be blank.");
            }
            resource.setTitle(request.title());
        }
        if (request.description() != null) {
            resource.setDescription(request.description());
        }
        if (request.language() != null) {
            if (request.language().isBlank()) {
                throw new ValidationException("language must not be blank.");
            }
            resource.setLanguage(request.language());
        }
        if (request.accessClassification() != null) {
            if (!"PUBLIC".equals(request.accessClassification())
                    && !"AUTHENTICATED".equals(request.accessClassification())) {
                throw new ValidationException("accessClassification must be PUBLIC or AUTHENTICATED.");
            }
            resource.setAccessClassification(request.accessClassification());
        }
        return toResponse(resourcesRepository.save(resource));
    }

    /**
     * DRAFT -&gt; PUBLISHED, in the same transaction as the {@code ResourcePublished} outbox
     * write. This is the real, production-firing trigger Phase 5's RAG indexing pipeline needs
     * — the dev-only demo seeder remains untouched and never calls this method.
     */
    @Transactional
    public ResourceResponse publishResource(UUID resourceId) {
        resources resource = findAny(resourceId);
        if (!STATUS_DRAFT.equals(resource.getStatus())) {
            throw new ConflictException("Only a DRAFT resource may be published.");
        }
        resource.setStatus(STATUS_PUBLISHED);
        resources published = resourcesRepository.save(resource);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("resourceId", published.getId());
        payload.put("resourceType", published.getResourceType());
        payload.put("title", published.getTitle());
        payload.put("accessClassification", published.getAccessClassification());
        payload.put("conceptIds", mappedConceptIds(published.getId()));
        payload.put("status", "PUBLISHED");
        // Always 1 in this slice — see ConceptPublished's identical note in CurriculumService.
        payload.put("version", 1);
        events.fact("ResourcePublished", "Resource", published.getId(), Instant.now(), payload);
        return toResponse(published);
    }

    private List<UUID> mappedConceptIds(UUID resourceId) {
        return mappingsRepository.findByResourceId(resourceId).stream()
                .map(resource_curriculum_mappings::getConceptId)
                .toList();
    }

    /** Unlike the public read methods, looks up a resource regardless of its current status. */
    private resources findAny(UUID resourceId) {
        return resourcesRepository.findById(resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("No resource exists with id " + resourceId));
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

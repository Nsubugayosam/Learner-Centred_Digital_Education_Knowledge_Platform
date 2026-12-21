package com.nilechainlabs.knowledge.curriculum.service;

import com.nilechainlabs.knowledge.curriculum.dto.ConceptCreateRequest;
import com.nilechainlabs.knowledge.curriculum.dto.ConceptResponse;
import com.nilechainlabs.knowledge.curriculum.dto.ConceptUpdateRequest;
import com.nilechainlabs.knowledge.curriculum.dto.SubjectResponse;
import com.nilechainlabs.knowledge.curriculum.exception.ConflictException;
import com.nilechainlabs.knowledge.curriculum.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.curriculum.exception.ValidationException;
import com.nilechainlabs.knowledge.curriculum.model.concepts;
import com.nilechainlabs.knowledge.curriculum.model.subjects;
import com.nilechainlabs.knowledge.curriculum.repository.concepts_repository;
import com.nilechainlabs.knowledge.curriculum.repository.subjects_repository;
import com.nilechainlabs.knowledge.kafka.KnowledgeEventWriter;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/**
 * Read-only browsing of published curriculum content (AGENTS.md §96 "browse subject → open
 * concept") plus the minimal DRAFT -&gt; PUBLISHED authoring lifecycle a real
 * {@code ConceptPublished} event requires (Phase 5 planning found no authoring workflow existed
 * at all — see the Phase 5 phase note). This is deliberately not a general curriculum-authoring
 * surface: no subject authoring, no archiving, no re-publication-with-version-bump — only what
 * removes the architectural gap blocking genuine RAG indexing events.
 */
@Service
@RequiredArgsConstructor
public class CurriculumService {

    private static final String STATUS_PUBLISHED = "PUBLISHED";
    private static final String STATUS_DRAFT = "DRAFT";

    private final subjects_repository subjectsRepository;
    private final concepts_repository conceptsRepository;
    private final KnowledgeEventWriter events;

    public List<SubjectResponse> listPublishedSubjects() {
        return subjectsRepository.findByStatus(STATUS_PUBLISHED).stream()
                .map(this::toResponse)
                .toList();
    }

    public List<ConceptResponse> listTopLevelConcepts(UUID subjectId) {
        if (subjectsRepository.findById(subjectId)
                .filter(subject -> STATUS_PUBLISHED.equals(subject.getStatus())).isEmpty()) {
            throw new ResourceNotFoundException("No subject exists with id " + subjectId);
        }
        return conceptsRepository.findBySubjectIdAndParentConceptIdIsNull(subjectId).stream()
                .filter(concept -> STATUS_PUBLISHED.equals(concept.getStatus()))
                .map(this::toResponse)
                .toList();
    }

    public ConceptResponse getConcept(UUID conceptId) {
        concepts concept = conceptsRepository.findById(conceptId)
                .filter(item -> STATUS_PUBLISHED.equals(item.getStatus()))
                .orElseThrow(() -> new ResourceNotFoundException("No concept exists with id " + conceptId));
        requirePublishedSubject(concept.getSubjectId());
        return toResponse(concept);
    }

    public List<ConceptResponse> listChildConcepts(UUID conceptId) {
        getConcept(conceptId);
        return conceptsRepository.findByParentConceptId(conceptId).stream()
                .filter(concept -> STATUS_PUBLISHED.equals(concept.getStatus()))
                .map(this::toResponse)
                .toList();
    }

    /** Creates a new DRAFT concept. No event fires yet — only {@link #publishConcept} does. */
    @Transactional
    public ConceptResponse createConcept(ConceptCreateRequest request) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ValidationException("name is required.");
        }
        if (request.subjectId() == null) {
            throw new ValidationException("subjectId is required.");
        }
        requirePublishedSubject(request.subjectId());
        if (request.parentConceptId() != null && !conceptsRepository.existsById(request.parentConceptId())) {
            throw new ValidationException("parentConceptId does not reference an existing concept.");
        }
        concepts saved = conceptsRepository.save(concepts.builder()
                .subjectId(request.subjectId())
                .parentConceptId(request.parentConceptId())
                .name(request.name())
                .description(request.description())
                .status(STATUS_DRAFT)
                .build());
        return toResponse(saved);
    }

    /** Edits are only permitted while the concept has not yet been published (see the DTO's
     *  rationale) — a published concept's content never silently changes underneath a learner
     *  or an AI explanation already grounded in it. */
    @Transactional
    public ConceptResponse updateConcept(UUID conceptId, ConceptUpdateRequest request) {
        concepts concept = findAny(conceptId);
        if (!STATUS_DRAFT.equals(concept.getStatus())) {
            throw new ConflictException("Only a DRAFT concept may be edited.");
        }
        if (request.name() != null) {
            if (request.name().isBlank()) {
                throw new ValidationException("name must not be blank.");
            }
            concept.setName(request.name());
        }
        if (request.description() != null) {
            concept.setDescription(request.description());
        }
        return toResponse(conceptsRepository.save(concept));
    }

    /**
     * DRAFT -&gt; PUBLISHED, in the same transaction as the {@code ConceptPublished} outbox write
     * (SR-INT-006 convention). This is the real, production-firing trigger Phase 5's RAG
     * indexing pipeline needs — not the dev-only demo seeder, which remains untouched and never
     * calls this method.
     */
    @Transactional
    public ConceptResponse publishConcept(UUID conceptId) {
        concepts concept = findAny(conceptId);
        if (!STATUS_DRAFT.equals(concept.getStatus())) {
            throw new ConflictException("Only a DRAFT concept may be published.");
        }
        concept.setStatus(STATUS_PUBLISHED);
        concepts published = conceptsRepository.save(concept);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("conceptId", published.getId());
        payload.put("subjectId", published.getSubjectId());
        payload.put("parentConceptId", published.getParentConceptId());
        payload.put("name", published.getName());
        payload.put("status", STATUS_PUBLISHED);
        // Always 1 in this slice: re-publication-with-version-bump is not built yet (see the
        // Phase 5 phase note's deliberately minimal scope) — never silently assume a later
        // version without the workflow that would actually produce one.
        payload.put("version", 1);
        events.fact("ConceptPublished", "Concept", published.getId(), Instant.now(), payload);
        return toResponse(published);
    }

    /** Unlike the public read methods, looks up a concept regardless of its current status. */
    private concepts findAny(UUID conceptId) {
        return conceptsRepository.findById(conceptId)
                .orElseThrow(() -> new ResourceNotFoundException("No concept exists with id " + conceptId));
    }

    private void requirePublishedSubject(UUID id) {
        if (subjectsRepository.findById(id)
                .filter(subject -> STATUS_PUBLISHED.equals(subject.getStatus())).isEmpty()) {
            throw new ResourceNotFoundException("Published subject is not available.");
        }
    }

    private SubjectResponse toResponse(subjects subject) {
        return SubjectResponse.builder()
                .id(subject.getId())
                .name(subject.getName())
                .code(subject.getCode())
                .status(subject.getStatus())
                .build();
    }

    private ConceptResponse toResponse(concepts concept) {
        return ConceptResponse.builder()
                .id(concept.getId())
                .subjectId(concept.getSubjectId())
                .parentConceptId(concept.getParentConceptId())
                .name(concept.getName())
                .description(concept.getDescription())
                .status(concept.getStatus())
                .build();
    }
}

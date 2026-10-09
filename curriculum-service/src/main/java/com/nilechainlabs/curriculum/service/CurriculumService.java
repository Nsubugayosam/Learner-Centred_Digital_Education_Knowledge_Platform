package com.nilechainlabs.curriculum.service;

import com.nilechainlabs.curriculum.dto.ConceptResponse;
import com.nilechainlabs.curriculum.dto.SubjectResponse;
import com.nilechainlabs.curriculum.exception.ResourceNotFoundException;
import com.nilechainlabs.curriculum.model.concepts;
import com.nilechainlabs.curriculum.model.subjects;
import com.nilechainlabs.curriculum.repository.concepts_repository;
import com.nilechainlabs.curriculum.repository.subjects_repository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Read-only in this first slice — browsing published curriculum content
 * (AGENTS.md §96 "browse subject → open concept"). Authoring/publication workflow is a separate,
 * later concern (not built here — see the Phase 1 phase note's Known Limitations).
 */
@Service
@RequiredArgsConstructor
public class CurriculumService {

    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private final subjects_repository subjectsRepository;
    private final concepts_repository conceptsRepository;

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

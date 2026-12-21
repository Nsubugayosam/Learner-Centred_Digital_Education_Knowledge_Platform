package com.nilechainlabs.knowledge.curriculum.service;

import com.nilechainlabs.knowledge.curriculum.dto.ConceptResponse;
import com.nilechainlabs.knowledge.curriculum.dto.SubjectResponse;
import com.nilechainlabs.knowledge.curriculum.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.curriculum.model.concepts;
import com.nilechainlabs.knowledge.curriculum.model.subjects;
import com.nilechainlabs.knowledge.curriculum.repository.concepts_repository;
import com.nilechainlabs.knowledge.curriculum.repository.subjects_repository;
import com.nilechainlabs.knowledge.kafka.KnowledgeEventWriter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CurriculumServiceTest {

    private subjects_repository subjectsRepository;
    private concepts_repository conceptsRepository;
    private CurriculumService curriculumService;

    @BeforeEach
    void setUp() {
        subjectsRepository = mock(subjects_repository.class);
        conceptsRepository = mock(concepts_repository.class);
        curriculumService = new CurriculumService(subjectsRepository, conceptsRepository,
                mock(KnowledgeEventWriter.class));
    }

    @Test
    void listPublishedSubjects_mapsEntitiesToResponses() {
        UUID subjectId = UUID.randomUUID();
        when(subjectsRepository.findByStatus("PUBLISHED")).thenReturn(List.of(
                subjects.builder().id(subjectId).name("Mathematics").code("MATH").status("PUBLISHED").build()));

        List<SubjectResponse> responses = curriculumService.listPublishedSubjects();

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).id()).isEqualTo(subjectId);
        assertThat(responses.get(0).code()).isEqualTo("MATH");
    }

    @Test
    void listTopLevelConcepts_throwsNotFound_whenSubjectDoesNotExist() {
        UUID subjectId = UUID.randomUUID();
        when(subjectsRepository.existsById(subjectId)).thenReturn(false);

        assertThatThrownBy(() -> curriculumService.listTopLevelConcepts(subjectId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void listTopLevelConcepts_returnsOnlyRootConcepts() {
        UUID subjectId = UUID.randomUUID();
        when(subjectsRepository.findById(subjectId)).thenReturn(Optional.of(
                subjects.builder().id(subjectId).status("PUBLISHED").build()));
        when(conceptsRepository.findBySubjectIdAndParentConceptIdIsNull(subjectId)).thenReturn(List.of(
                concepts.builder().id(UUID.randomUUID()).subjectId(subjectId).name("Algebra").status("PUBLISHED").build()));

        List<ConceptResponse> responses = curriculumService.listTopLevelConcepts(subjectId);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).parentConceptId()).isNull();
    }

    @Test
    void getConcept_throwsNotFound_whenConceptDoesNotExist() {
        UUID conceptId = UUID.randomUUID();
        when(conceptsRepository.findById(conceptId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> curriculumService.getConcept(conceptId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.library.dto.ResourceResponse;
import com.nilechainlabs.knowledge.library.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.library.model.resource_curriculum_mappings;
import com.nilechainlabs.knowledge.library.model.resources;
import com.nilechainlabs.knowledge.library.repository.resource_curriculum_mappings_repository;
import com.nilechainlabs.knowledge.library.repository.resources_repository;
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

class LibraryServiceTest {

    private resources_repository resourcesRepository;
    private resource_curriculum_mappings_repository mappingsRepository;
    private LibraryService libraryService;

    @BeforeEach
    void setUp() {
        resourcesRepository = mock(resources_repository.class);
        mappingsRepository = mock(resource_curriculum_mappings_repository.class);
        libraryService = new LibraryService(resourcesRepository, mappingsRepository,
                mock(KnowledgeEventWriter.class));
    }

    @Test
    void findByConceptId_returnsResourcesMappedToTheConcept() {
        UUID conceptId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(mappingsRepository.findByConceptId(conceptId)).thenReturn(List.of(
                resource_curriculum_mappings.builder().resourceId(resourceId).conceptId(conceptId).build()));
        when(resourcesRepository.findAllById(List.of(resourceId))).thenReturn(List.of(
                resources.builder().id(resourceId).title("Intro to Linear Equations")
                        .resourceType("ARTICLE").status("PUBLISHED").language("en")
                        .accessClassification("PUBLIC").build()));

        List<ResourceResponse> responses = libraryService.findByConceptId(conceptId);

        assertThat(responses).hasSize(1);
        assertThat(responses.get(0).title()).isEqualTo("Intro to Linear Equations");
    }

    @Test
    void findByConceptId_returnsEmpty_whenNoMappingsExist() {
        UUID conceptId = UUID.randomUUID();
        when(mappingsRepository.findByConceptId(conceptId)).thenReturn(List.of());
        when(resourcesRepository.findAllById(List.of())).thenReturn(List.of());

        assertThat(libraryService.findByConceptId(conceptId)).isEmpty();
    }

    @Test
    void getResource_throwsNotFound_whenResourceDoesNotExist() {
        UUID resourceId = UUID.randomUUID();
        when(resourcesRepository.findById(resourceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> libraryService.getResource(resourceId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}

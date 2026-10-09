package com.nilechainlabs.learner.service;

import com.nilechainlabs.learner.dto.LearnerProfileRequest;
import com.nilechainlabs.learner.dto.LearnerProfileResponse;
import com.nilechainlabs.learner.exception.ConflictException;
import com.nilechainlabs.learner.exception.ResourceNotFoundException;
import com.nilechainlabs.learner.kafka.EventPublisher;
import com.nilechainlabs.learner.model.learners;
import com.nilechainlabs.learner.repository.learners_repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LearnerServiceTest {

    private learners_repository learnersRepository;
    private EventPublisher eventPublisher;
    private LearnerService learnerService;

    @BeforeEach
    void setUp() {
        learnersRepository = mock(learners_repository.class);
        eventPublisher = mock(EventPublisher.class);
        learnerService = new LearnerService(learnersRepository, eventPublisher);
    }

    @Test
    void createForUser_createsProfileAndPublishesLearnerCreated_whenNoneExistsYet() {
        UUID userId = UUID.randomUUID();
        when(learnersRepository.existsByUserId(userId)).thenReturn(false);
        UUID learnerId = UUID.randomUUID();
        when(learnersRepository.saveAndFlush(any(learners.class))).thenAnswer(inv -> {
            learners requested = inv.getArgument(0);
            requested.setId(learnerId);
            requested.setCreatedAt(LocalDateTime.now());
            requested.setUpdatedAt(LocalDateTime.now());
            return requested;
        });

        LearnerProfileResponse response = learnerService.createForUser(userId);

        assertThat(response.id()).isEqualTo(learnerId);
        assertThat(response.userId()).isEqualTo(userId);
        assertThat(response.status()).isEqualTo("ACTIVE");
        assertThat(response.preferredLanguage()).isEqualTo("en");
        verify(eventPublisher).enqueueLearnerCreated(any());
    }

    @Test
    void createForUser_rejectsSecondProfileForSameUser() {
        UUID userId = UUID.randomUUID();
        when(learnersRepository.existsByUserId(userId)).thenReturn(true);

        assertThatThrownBy(() -> learnerService.createForUser(userId))
                .isInstanceOf(ConflictException.class);

        verify(learnersRepository, never()).saveAndFlush(any());
        verify(eventPublisher, never()).enqueueLearnerCreated(any());
    }

    @Test
    void getByUserId_throwsNotFound_whenNoProfileExists() {
        UUID userId = UUID.randomUUID();
        when(learnersRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> learnerService.getByUserId(userId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void updateByUserId_onlyChangesProvidedFields() {
        UUID userId = UUID.randomUUID();
        learners existing = learners.builder()
                .id(UUID.randomUUID())
                .userId(userId)
                .status("ACTIVE")
                .preferredLanguage("en")
                .educationLevelReference(null)
                .build();
        when(learnersRepository.findByUserId(userId)).thenReturn(Optional.of(existing));
        when(learnersRepository.saveAndFlush(any(learners.class))).thenAnswer(inv -> inv.getArgument(0));

        LearnerProfileResponse response = learnerService.updateByUserId(userId,
                new LearnerProfileRequest("KCSE-O-LEVEL", null));

        assertThat(response.educationLevelReference()).isEqualTo("KCSE-O-LEVEL");
        assertThat(response.preferredLanguage()).isEqualTo("en");
    }
}

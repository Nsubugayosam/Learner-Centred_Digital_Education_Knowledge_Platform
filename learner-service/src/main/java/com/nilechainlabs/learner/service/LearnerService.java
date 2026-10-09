package com.nilechainlabs.learner.service;

import com.nilechainlabs.learner.dto.LearnerProfileRequest;
import com.nilechainlabs.learner.dto.LearnerProfileResponse;
import com.nilechainlabs.learner.events.LearnerCreatedEvent;
import com.nilechainlabs.learner.exception.ConflictException;
import com.nilechainlabs.learner.exception.ResourceNotFoundException;
import com.nilechainlabs.learner.kafka.EventPublisher;
import com.nilechainlabs.learner.model.learners;
import com.nilechainlabs.learner.repository.learners_repository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Owns the Learner Profile lifecycle. Deliberately has no notion of organisation membership,
 * coaching relationship, or school — a learner created here is immediately independently usable
 * (docs/platform/17-implementation-roadmap.md §96 "First Phase 1 Goal": an independent learner can
 * authenticate, have a learner profile, and proceed — without organisation membership).
 */
@Service
@RequiredArgsConstructor
public class LearnerService {

    private static final String DEFAULT_LANGUAGE = "en";
    private static final String STATUS_ACTIVE = "ACTIVE";

    private final learners_repository learnersRepository;
    private final EventPublisher eventPublisher;

    @Transactional
    public LearnerProfileResponse createForUser(UUID userId) {
        if (learnersRepository.existsByUserId(userId)) {
            throw new ConflictException("A learner profile already exists for this user");
        }

        // saveAndFlush, not save: @CreationTimestamp/@UpdateTimestamp are populated by Hibernate
        // at flush time, not at persist() — reading them from the returned entity before a flush
        // (as toResponse() below does) would return null. Caught by real end-to-end verification
        // through the running stack, not by the mocked-repository unit tests.
        learners saved = learnersRepository.saveAndFlush(learners.builder()
                .userId(userId)
                .status(STATUS_ACTIVE)
                .preferredLanguage(DEFAULT_LANGUAGE)
                .build());

        eventPublisher.enqueueLearnerCreated(
                LearnerCreatedEvent.builder()
                        .learnerId(saved.getId())
                        .userId(saved.getUserId())
                        .createdAt(Instant.now())
                        .build());

        return toResponse(saved);
    }

    public LearnerProfileResponse getByUserId(UUID userId) {
        learners learner = learnersRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No learner profile exists for this user"));
        return toResponse(learner);
    }

    @Transactional
    public LearnerProfileResponse updateByUserId(UUID userId, LearnerProfileRequest request) {
        learners learner = learnersRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("No learner profile exists for this user"));

        if (request.educationLevelReference() != null) {
            learner.setEducationLevelReference(request.educationLevelReference());
        }
        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            learner.setPreferredLanguage(request.preferredLanguage());
        }

        learners saved = learnersRepository.saveAndFlush(learner);
        eventPublisher.enqueueLearnerUpdated(saved.getId(), userId);
        return toResponse(saved);
    }

    private LearnerProfileResponse toResponse(learners learner) {
        return LearnerProfileResponse.builder()
                .id(learner.getId())
                .userId(learner.getUserId())
                .status(learner.getStatus())
                .educationLevelReference(learner.getEducationLevelReference())
                .preferredLanguage(learner.getPreferredLanguage())
                .createdAt(learner.getCreatedAt())
                .updatedAt(learner.getUpdatedAt())
                .build();
    }
}

package com.nilechainlabs.library.service;

import com.nilechainlabs.library.dto.BookmarkRequest;
import com.nilechainlabs.library.dto.BookmarkResponse;
import com.nilechainlabs.library.dto.ReaderStateRequest;
import com.nilechainlabs.library.dto.ReaderStateResponse;
import com.nilechainlabs.library.exception.LearnerNotProjectedException;
import com.nilechainlabs.library.exception.ResourceNotFoundException;
import com.nilechainlabs.library.model.bookmarks;
import com.nilechainlabs.library.model.reader_states;
import com.nilechainlabs.library.repository.bookmarks_repository;
import com.nilechainlabs.library.repository.learner_projections_repository;
import com.nilechainlabs.library.repository.reader_states_repository;
import com.nilechainlabs.library.repository.resources_repository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Self-service only: every method resolves "the current learner" from the caller's own userId
 * via {@link com.nilechainlabs.library.repository.learner_projections_repository} — never from a
 * client-supplied learnerId, so one learner can never read or modify another's reading state
 * (same self-service principle as learner-service's own endpoints).
 *
 * <p>"Reading completion does not imply understanding" (docs/platform/07-data-architecture-database-design.md
 * §51) — this service never writes to Learner Progress's domain (AGENTS.md §13-14); it only
 * records the learner's own reading position and bookmarks.
 */
@Service
@RequiredArgsConstructor
public class ReaderService {

    private final learner_projections_repository learnerProjectionsRepository;
    private final resources_repository resourcesRepository;
    private final reader_states_repository readerStatesRepository;
    private final bookmarks_repository bookmarksRepository;

    @Transactional
    public ReaderStateResponse upsertReaderState(UUID userId, UUID resourceId, ReaderStateRequest request) {
        UUID learnerId = resolveLearnerId(userId);
        requireResourceExists(resourceId);

        reader_states state = readerStatesRepository.findByLearnerIdAndResourceId(learnerId, resourceId)
                .orElseGet(() -> reader_states.builder()
                        .learnerId(learnerId)
                        .resourceId(resourceId)
                        .percentageComplete(BigDecimal.ZERO)
                        .build());

        if (request.position() != null) {
            state.setPosition(request.position());
        }
        if (request.percentageComplete() != null) {
            state.setPercentageComplete(request.percentageComplete());
        }
        state.setLastOpenedAt(LocalDateTime.now());

        reader_states saved = readerStatesRepository.saveAndFlush(state);
        return toResponse(saved);
    }

    public ReaderStateResponse getReaderState(UUID userId, UUID resourceId) {
        UUID learnerId = resolveLearnerId(userId);
        reader_states state = readerStatesRepository.findByLearnerIdAndResourceId(learnerId, resourceId)
                .orElseThrow(() -> new ResourceNotFoundException("No reading progress recorded for this resource yet"));
        return toResponse(state);
    }

    @Transactional
    public BookmarkResponse createBookmark(UUID userId, UUID resourceId, BookmarkRequest request) {
        UUID learnerId = resolveLearnerId(userId);
        requireResourceExists(resourceId);

        bookmarks saved = bookmarksRepository.saveAndFlush(bookmarks.builder()
                .learnerId(learnerId)
                .resourceId(resourceId)
                .position(request.position())
                .note(request.note())
                .build());

        return toResponse(saved);
    }

    public List<BookmarkResponse> listBookmarks(UUID userId) {
        UUID learnerId = resolveLearnerId(userId);
        return bookmarksRepository.findByLearnerId(learnerId).stream()
                .map(this::toResponse)
                .toList();
    }

    /** SR-LIB-005: remove only a bookmark belonging to the authenticated learner. */
    @Transactional
    public void removeBookmark(UUID userId, UUID bookmarkId) {
        UUID learnerId = resolveLearnerId(userId);
        bookmarks bookmark = bookmarksRepository.findByIdAndLearnerId(bookmarkId, learnerId)
                .orElseThrow(() -> new ResourceNotFoundException("No bookmark exists for this learner"));
        bookmarksRepository.delete(bookmark);
    }

    private UUID resolveLearnerId(UUID userId) {
        return learnerProjectionsRepository.findByUserId(userId)
                .map(com.nilechainlabs.library.model.learner_projections::getLearnerId)
                .orElseThrow(LearnerNotProjectedException::new);
    }

    private void requireResourceExists(UUID resourceId) {
        if (!resourcesRepository.existsById(resourceId)) {
            throw new ResourceNotFoundException("No resource exists with id " + resourceId);
        }
    }

    private ReaderStateResponse toResponse(reader_states state) {
        return ReaderStateResponse.builder()
                .resourceId(state.getResourceId())
                .position(state.getPosition())
                .percentageComplete(state.getPercentageComplete())
                .lastOpenedAt(state.getLastOpenedAt())
                .build();
    }

    private BookmarkResponse toResponse(bookmarks bookmark) {
        return BookmarkResponse.builder()
                .id(bookmark.getId())
                .resourceId(bookmark.getResourceId())
                .position(bookmark.getPosition())
                .note(bookmark.getNote())
                .createdAt(bookmark.getCreatedAt())
                .build();
    }
}

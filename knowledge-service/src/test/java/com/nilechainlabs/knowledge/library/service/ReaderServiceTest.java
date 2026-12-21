package com.nilechainlabs.knowledge.library.service;

import com.nilechainlabs.knowledge.kafka.KnowledgeEventWriter;
import com.nilechainlabs.knowledge.library.dto.BookmarkRequest;
import com.nilechainlabs.knowledge.library.dto.BookmarkResponse;
import com.nilechainlabs.knowledge.library.dto.ReaderStateRequest;
import com.nilechainlabs.knowledge.library.dto.ReaderStateResponse;
import com.nilechainlabs.knowledge.library.exception.LearnerNotProjectedException;
import com.nilechainlabs.knowledge.library.exception.ResourceNotFoundException;
import com.nilechainlabs.knowledge.library.model.bookmarks;
import com.nilechainlabs.knowledge.library.model.learner_projections;
import com.nilechainlabs.knowledge.library.model.reader_states;
import com.nilechainlabs.knowledge.library.repository.bookmarks_repository;
import com.nilechainlabs.knowledge.library.repository.learner_projections_repository;
import com.nilechainlabs.knowledge.library.repository.reader_states_repository;
import com.nilechainlabs.knowledge.library.repository.resources_repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

class ReaderServiceTest {

    private learner_projections_repository learnerProjectionsRepository;
    private resources_repository resourcesRepository;
    private reader_states_repository readerStatesRepository;
    private bookmarks_repository bookmarksRepository;
    private KnowledgeEventWriter events;
    private ReaderService readerService;

    @BeforeEach
    void setUp() {
        learnerProjectionsRepository = mock(learner_projections_repository.class);
        resourcesRepository = mock(resources_repository.class);
        readerStatesRepository = mock(reader_states_repository.class);
        bookmarksRepository = mock(bookmarks_repository.class);
        events = mock(KnowledgeEventWriter.class);
        readerService = new ReaderService(learnerProjectionsRepository, resourcesRepository,
                readerStatesRepository, bookmarksRepository, events);
    }

    @Test
    void upsertReaderState_throwsLearnerNotProjected_whenNoProjectionExists() {
        UUID userId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> readerService.upsertReaderState(userId, UUID.randomUUID(),
                new ReaderStateRequest("page-1", BigDecimal.TEN)))
                .isInstanceOf(LearnerNotProjectedException.class);
    }

    @Test
    void upsertReaderState_throwsNotFound_whenResourceDoesNotExist() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(resourcesRepository.existsById(resourceId)).thenReturn(false);

        assertThatThrownBy(() -> readerService.upsertReaderState(userId, resourceId,
                new ReaderStateRequest("page-1", BigDecimal.TEN)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void upsertReaderState_createsNewState_whenNoneExistsYet() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(resourcesRepository.existsById(resourceId)).thenReturn(true);
        when(readerStatesRepository.findByLearnerIdAndResourceId(learnerId, resourceId)).thenReturn(Optional.empty());
        when(readerStatesRepository.saveAndFlush(any(reader_states.class))).thenAnswer(inv -> inv.getArgument(0));

        ReaderStateResponse response = readerService.upsertReaderState(userId, resourceId,
                new ReaderStateRequest("page-5", new BigDecimal("42.50")));

        assertThat(response.position()).isEqualTo("page-5");
        assertThat(response.percentageComplete()).isEqualTo(new BigDecimal("42.50"));
        assertThat(response.lastOpenedAt()).isNotNull();
    }

    @Test
    void upsertReaderState_publishesResourceAccessedOnlyOnTheFirstOpen() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(resourcesRepository.existsById(resourceId)).thenReturn(true);
        reader_states saved = reader_states.builder().learnerId(learnerId).resourceId(resourceId)
                .percentageComplete(BigDecimal.ONE).build();
        when(readerStatesRepository.saveAndFlush(any())).thenReturn(saved);
        when(readerStatesRepository.findByLearnerIdAndResourceId(learnerId, resourceId))
                .thenReturn(Optional.empty()).thenReturn(Optional.of(saved));

        readerService.upsertReaderState(userId, resourceId, new ReaderStateRequest("page-1", BigDecimal.ONE));
        readerService.upsertReaderState(userId, resourceId, new ReaderStateRequest("page-2", BigDecimal.TEN));

        verify(events, times(1)).fact(eq("ResourceAccessed"), eq("Resource"), eq(resourceId), any(), any());
    }

    @Test
    void getReaderState_throwsNotFound_whenNeverOpened() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(readerStatesRepository.findByLearnerIdAndResourceId(learnerId, resourceId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> readerService.getReaderState(userId, resourceId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createBookmark_andListBookmarks_roundTrip() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID resourceId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(resourcesRepository.existsById(resourceId)).thenReturn(true);
        when(bookmarksRepository.saveAndFlush(any(bookmarks.class))).thenAnswer(inv -> {
            bookmarks b = inv.getArgument(0);
            b.setId(UUID.randomUUID());
            return b;
        });

        BookmarkResponse created = readerService.createBookmark(userId, resourceId,
                new BookmarkRequest("page-3", "Review this before the test"));

        assertThat(created.note()).isEqualTo("Review this before the test");

        when(bookmarksRepository.findByLearnerId(learnerId)).thenReturn(List.of(
                bookmarks.builder().id(created.id()).learnerId(learnerId).resourceId(resourceId)
                        .position("page-3").note("Review this before the test").build()));

        List<BookmarkResponse> listed = readerService.listBookmarks(userId);

        assertThat(listed).hasSize(1);
        assertThat(listed.get(0).resourceId()).isEqualTo(resourceId);
    }

    @Test
    void removeBookmark_deletesOnlyTheAuthenticatedLearnersBookmark() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID bookmarkId = UUID.randomUUID();
        bookmarks bookmark = bookmarks.builder().id(bookmarkId).learnerId(learnerId).build();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(bookmarksRepository.findByIdAndLearnerId(bookmarkId, learnerId)).thenReturn(Optional.of(bookmark));

        readerService.removeBookmark(userId, bookmarkId);

        verify(bookmarksRepository).delete(bookmark);
    }

    @Test
    void removeBookmark_rejectsUnknownOrOtherLearnersBookmark() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();
        UUID bookmarkId = UUID.randomUUID();
        when(learnerProjectionsRepository.findByUserId(userId)).thenReturn(Optional.of(
                learner_projections.builder().userId(userId).learnerId(learnerId).build()));
        when(bookmarksRepository.findByIdAndLearnerId(bookmarkId, learnerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> readerService.removeBookmark(userId, bookmarkId))
                .isInstanceOf(ResourceNotFoundException.class);
        verify(bookmarksRepository, never()).delete(any(bookmarks.class));
    }
}

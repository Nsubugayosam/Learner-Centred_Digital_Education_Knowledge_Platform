package com.nilechainlabs.knowledge.library.controller;

import com.nilechainlabs.knowledge.library.dto.BookmarkRequest;
import com.nilechainlabs.knowledge.library.dto.BookmarkResponse;
import com.nilechainlabs.knowledge.library.dto.ReaderStateRequest;
import com.nilechainlabs.knowledge.library.dto.ReaderStateResponse;
import com.nilechainlabs.knowledge.library.service.ReaderService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Self-service only — see {@link ReaderService}. Every path here is gated by
 * {@link com.nilechainlabs.knowledge.config.SecurityConfig} (unlike the public discovery endpoints
 * on {@link LibraryController}), since reading position and bookmarks are personal data.
 */
@RestController
@RequestMapping("/api/v1/library")
@RequiredArgsConstructor
public class ReaderController {

    private final ReaderService readerService;

    @PutMapping("/resources/{resourceId}/reader-state")
    public ReaderStateResponse upsertReaderState(JwtAuthenticationToken auth,
                                                  @PathVariable UUID resourceId,
                                                  @RequestBody ReaderStateRequest request) {
        return readerService.upsertReaderState(userIdOf(auth), resourceId, request);
    }

    @GetMapping("/resources/{resourceId}/reader-state")
    public ReaderStateResponse getReaderState(JwtAuthenticationToken auth, @PathVariable UUID resourceId) {
        return readerService.getReaderState(userIdOf(auth), resourceId);
    }

    @PostMapping("/resources/{resourceId}/bookmarks")
    public BookmarkResponse createBookmark(JwtAuthenticationToken auth,
                                            @PathVariable UUID resourceId,
                                            @RequestBody BookmarkRequest request) {
        return readerService.createBookmark(userIdOf(auth), resourceId, request);
    }

    @GetMapping("/bookmarks")
    public List<BookmarkResponse> listBookmarks(JwtAuthenticationToken auth) {
        return readerService.listBookmarks(userIdOf(auth));
    }

    @DeleteMapping("/bookmarks/{bookmarkId}")
    public ResponseEntity<Void> removeBookmark(JwtAuthenticationToken auth, @PathVariable UUID bookmarkId) {
        readerService.removeBookmark(userIdOf(auth), bookmarkId);
        return ResponseEntity.noContent().build();
    }

    private UUID userIdOf(JwtAuthenticationToken auth) {
        return UUID.fromString(auth.getToken().getClaimAsString("userId"));
    }
}

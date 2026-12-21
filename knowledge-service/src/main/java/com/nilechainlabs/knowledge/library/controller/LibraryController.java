package com.nilechainlabs.knowledge.library.controller;

import com.nilechainlabs.knowledge.library.dto.ResourceCreateRequest;
import com.nilechainlabs.knowledge.library.dto.ResourceResponse;
import com.nilechainlabs.knowledge.library.dto.ResourceUpdateRequest;
import com.nilechainlabs.knowledge.library.service.LibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Reads are a public discovery surface; the create/update/publish routes below require
 * {@code LIBRARY:CREATE} — see {@link com.nilechainlabs.knowledge.config.SecurityConfig}.
 */
@RestController
@RequestMapping("/api/v1/library")
@RequiredArgsConstructor
public class LibraryController {

    private final LibraryService libraryService;

    @GetMapping("/resources")
    public List<ResourceResponse> findByConcept(@RequestParam UUID conceptId) {
        return libraryService.findByConceptId(conceptId);
    }

    @GetMapping("/resources/{resourceId}")
    public ResourceResponse getResource(@PathVariable UUID resourceId) {
        return libraryService.getResource(resourceId);
    }

    @PostMapping("/resources")
    public ResponseEntity<ResourceResponse> createResource(@RequestBody ResourceCreateRequest request) {
        return new ResponseEntity<>(libraryService.createResource(request), HttpStatus.CREATED);
    }

    @PatchMapping("/resources/{resourceId}")
    public ResourceResponse updateResource(@PathVariable UUID resourceId,
            @RequestBody ResourceUpdateRequest request) {
        return libraryService.updateResource(resourceId, request);
    }

    @PostMapping("/resources/{resourceId}/publish")
    public ResourceResponse publishResource(@PathVariable UUID resourceId) {
        return libraryService.publishResource(resourceId);
    }
}

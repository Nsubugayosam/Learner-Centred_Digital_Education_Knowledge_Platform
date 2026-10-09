package com.nilechainlabs.library.controller;

import com.nilechainlabs.library.dto.ResourceResponse;
import com.nilechainlabs.library.service.LibraryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Public, read-only discovery surface — see {@link com.nilechainlabs.library.config.SecurityConfig}. */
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
}

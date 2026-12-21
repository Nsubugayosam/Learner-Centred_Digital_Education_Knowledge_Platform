package com.nilechainlabs.knowledge.curriculum.controller;

import com.nilechainlabs.knowledge.curriculum.dto.ConceptCreateRequest;
import com.nilechainlabs.knowledge.curriculum.dto.ConceptResponse;
import com.nilechainlabs.knowledge.curriculum.dto.ConceptUpdateRequest;
import com.nilechainlabs.knowledge.curriculum.dto.SubjectResponse;
import com.nilechainlabs.knowledge.curriculum.service.CurriculumService;
import com.nilechainlabs.knowledge.curriculum.service.PublicationBackfillService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Reads are a public browsing surface; the create/update/publish routes below require
 * {@code CURRICULUM:CREATE} — see {@link com.nilechainlabs.knowledge.config.SecurityConfig}.
 */
@RestController
@RequestMapping("/api/v1/curriculum")
@RequiredArgsConstructor
public class CurriculumController {

    private final CurriculumService curriculumService;
    private final PublicationBackfillService backfill;

    @GetMapping("/subjects")
    public List<SubjectResponse> listSubjects() {
        return curriculumService.listPublishedSubjects();
    }

    @GetMapping("/subjects/{subjectId}/concepts")
    public List<ConceptResponse> listTopLevelConcepts(@PathVariable UUID subjectId) {
        return curriculumService.listTopLevelConcepts(subjectId);
    }

    @GetMapping("/concepts/{conceptId}")
    public ConceptResponse getConcept(@PathVariable UUID conceptId) {
        return curriculumService.getConcept(conceptId);
    }

    @GetMapping("/concepts/{conceptId}/children")
    public List<ConceptResponse> listChildConcepts(@PathVariable UUID conceptId) {
        return curriculumService.listChildConcepts(conceptId);
    }
    /** Recovery only: emits ConceptPublished for already-published concepts that never had one. */
    @PostMapping("/admin/backfill-publication-facts")
    public java.util.Map<String, Integer> backfillPublicationFacts() {
        return java.util.Map.of("emitted", backfill.backfillConcepts());
    }


    @PostMapping("/concepts")
    public ResponseEntity<ConceptResponse> createConcept(@RequestBody ConceptCreateRequest request) {
        return new ResponseEntity<>(curriculumService.createConcept(request), HttpStatus.CREATED);
    }

    @PatchMapping("/concepts/{conceptId}")
    public ConceptResponse updateConcept(@PathVariable UUID conceptId,
            @RequestBody ConceptUpdateRequest request) {
        return curriculumService.updateConcept(conceptId, request);
    }

    @PostMapping("/concepts/{conceptId}/publish")
    public ConceptResponse publishConcept(@PathVariable UUID conceptId) {
        return curriculumService.publishConcept(conceptId);
    }
}

package com.nilechainlabs.curriculum.controller;

import com.nilechainlabs.curriculum.dto.ConceptResponse;
import com.nilechainlabs.curriculum.dto.SubjectResponse;
import com.nilechainlabs.curriculum.service.CurriculumService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/** Public, read-only browsing surface — see {@link com.nilechainlabs.curriculum.config.SecurityConfig}. */
@RestController
@RequestMapping("/api/v1/curriculum")
@RequiredArgsConstructor
public class CurriculumController {

    private final CurriculumService curriculumService;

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
}

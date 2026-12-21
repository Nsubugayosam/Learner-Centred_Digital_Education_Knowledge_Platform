package com.nilechainlabs.knowledge.curriculum.config;

import com.nilechainlabs.knowledge.curriculum.model.concepts;
import com.nilechainlabs.knowledge.curriculum.model.subjects;
import com.nilechainlabs.knowledge.curriculum.repository.concepts_repository;
import com.nilechainlabs.knowledge.curriculum.repository.subjects_repository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Seeds one demo Subject with a couple of top-level Concepts so a freshly booted dev environment
 * has something to browse (AGENTS.md §96's "browse subject → open concept" journey needs real
 * content to demonstrate against). Gated {@code @Profile("!prod")} + {@code app.seed-demo-data}
 * (default true) — never runs against a real deployment, same convention as
 * authentication-service's {@code DemoDataInitializer}. Real content authoring is a separate,
 * later concern (not built here).
 */
@Slf4j
@Profile("!prod")
@Component("curriculumDemoDataInitializer")
@ConditionalOnProperty(prefix = "app", name = "seed-demo-data", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private final subjects_repository subjectsRepository;
    private final concepts_repository conceptsRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (!subjectsRepository.findByStatus(STATUS_PUBLISHED).isEmpty()) {
            log.info("Curriculum demo data already present, skipping seed.");
            return;
        }

        subjects mathematics = subjectsRepository.save(subjects.builder()
                .name("Mathematics")
                .code("MATH")
                .status(STATUS_PUBLISHED)
                .build());

        concepts algebra = conceptsRepository.save(concepts.builder()
                .subjectId(mathematics.getId())
                .name("Algebra")
                .description("Working with variables, expressions, and equations.")
                .status(STATUS_PUBLISHED)
                .build());

        conceptsRepository.save(concepts.builder()
                .subjectId(mathematics.getId())
                .parentConceptId(algebra.getId())
                .name("Linear Equations")
                .description("Solving equations of the form ax + b = c.")
                .status(STATUS_PUBLISHED)
                .build());

        log.info("Curriculum demo data seeded: subject={}, concepts=2", mathematics.getName());
    }
}

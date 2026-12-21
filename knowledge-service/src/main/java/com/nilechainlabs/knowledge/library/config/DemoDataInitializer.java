package com.nilechainlabs.knowledge.library.config;

import com.nilechainlabs.knowledge.library.model.resources;
import com.nilechainlabs.knowledge.library.repository.resources_repository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Seeds one demo Resource so a freshly booted dev environment has something to discover/retrieve.
 * Deliberately does NOT seed a {@code resource_curriculum_mappings} row here: the concept id it
 * would reference is Curriculum module's randomly-generated demo concept id, owned by a
 * different service/schema — wiring the two services' demo data together at startup would need
 * either a synchronous cross-service call (AGENTS.md §29, avoided) or fragile coordination of
 * "well-known" ids across two independently-seeded databases. The mapping is instead created
 * manually during Phase 1 end-to-end verification using the real running concept id — see the
 * Phase 1 phase note. Gated {@code @Profile("!prod")} + {@code app.seed-demo-data} (default true),
 * same convention as the other services.
 */
@Slf4j
@Profile("!prod")
@Component("libraryDemoDataInitializer")
@ConditionalOnProperty(prefix = "app", name = "seed-demo-data", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

    private static final String STATUS_PUBLISHED = "PUBLISHED";

    private final resources_repository resourcesRepository;

    @Override
    public void run(ApplicationArguments args) {
        if (!resourcesRepository.findAll().isEmpty()) {
            log.info("Library demo data already present, skipping seed.");
            return;
        }

        resources resource = resourcesRepository.save(resources.builder()
                .resourceType("ARTICLE")
                .title("Introduction to Linear Equations")
                .description("A short reference article explaining how to solve ax + b = c.")
                .status(STATUS_PUBLISHED)
                .language("en")
                .accessClassification("PUBLIC")
                .build());

        log.info("Library demo data seeded: resource={}", resource.getTitle());
    }
}

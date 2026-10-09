package com.nilechainlabs.learner.dto;

/** Fields a learner may set about themselves. {@code educationLevelReference} is a free-form
 *  external reference for this first slice — Curriculum Service owns the authoritative framework
 *  once it exists; this is not validated against it yet. */
public record LearnerProfileRequest(
        String educationLevelReference,
        String preferredLanguage) {
}

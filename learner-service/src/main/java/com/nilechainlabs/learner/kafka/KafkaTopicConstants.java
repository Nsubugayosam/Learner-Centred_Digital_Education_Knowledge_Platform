package com.nilechainlabs.learner.kafka;

/**
 * Kafka topic names — {@code education.<domain>.events} per AGENTS.md §31. This service only ever
 * references these topics, never creates them — provisioning is infrastructure-owned (see
 * {@code infra/kafka/topics.conf}, the single authoritative manifest, and
 * {@code infra/kafka/init-topics.sh}). Every constant here must have a matching line in that
 * manifest — {@code KafkaTopicManifestConsistencyTest} enforces that at build time.
 */
public final class KafkaTopicConstants {

    private KafkaTopicConstants() {
    }

    /** Learner domain events (profile created, updated, ...). */
    public static final String LEARNER_EVENTS = "education.learner.events";
}

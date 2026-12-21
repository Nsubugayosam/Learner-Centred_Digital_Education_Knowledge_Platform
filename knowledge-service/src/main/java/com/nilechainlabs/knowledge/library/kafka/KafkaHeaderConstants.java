package com.nilechainlabs.knowledge.library.kafka;

/** Kafka record header names used alongside the JSON envelope body. Mirrors the other services'
 *  copy. */
public final class KafkaHeaderConstants {

    private KafkaHeaderConstants() {
    }

    public static final String EVENT_TYPE = "eventType";
}

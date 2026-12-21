package com.nilechainlabs.knowledge.library.kafka;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nilechainlabs.knowledge.library.service.LearnerProjectionService;
import com.nilechainlabs.knowledge.library.exception.InvalidLearnerEventException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.internals.RecordHeader;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;

import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.Map;
import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LearnerProjectionConsumerTest {

    private LearnerProjectionService projections;
    private LearnerProjectionConsumer consumer;
    private Acknowledgment ack;

    @BeforeEach
    void setUp() {
        projections = mock(LearnerProjectionService.class);
        consumer = new LearnerProjectionConsumer(new ObjectMapper(), projections);
        ack = mock(Acknowledgment.class);
    }

    @Test
    void onLearnerEvent_savesProjection_forLearnerCreatedEvent() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();

        ConsumerRecord<String, String> record = learnerCreatedRecord(userId, learnerId);
        consumer.onLearnerEvent(record, ack);

        verify(projections).project(userId, learnerId);
        verify(ack).acknowledge();
    }

    @Test
    void onLearnerEvent_propagatesProjectionFailureWithoutAcknowledging() {
        UUID userId = UUID.randomUUID();
        UUID learnerId = UUID.randomUUID();

        ConsumerRecord<String, String> record = learnerCreatedRecord(userId, learnerId);
        doThrow(new org.springframework.dao.DataAccessResourceFailureException("test outage"))
                .when(projections).project(userId, learnerId);
        assertThatThrownBy(() -> consumer.onLearnerEvent(record, ack))
                .isInstanceOf(org.springframework.dao.DataAccessResourceFailureException.class);
        verify(ack, never()).acknowledge();
    }

    @Test
    void malformedJsonIsRejectedWithoutAcknowledging() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("education.learner.events", 0, 0,
                "key", "private invalid input");
        assertThatThrownBy(() -> consumer.onLearnerEvent(record, ack))
                .isInstanceOf(InvalidLearnerEventException.class)
                .hasMessage("Learner event JSON is invalid");
        verify(projections, never()).project(any(), any());
        verify(ack, never()).acknowledge();
    }

    @Test
    void versionOneEnvelopeWithoutHeadersCommitsBeforeAcknowledging() throws Exception {
        UUID user = UUID.randomUUID();
        UUID learner = UUID.randomUUID();
        consumer.onLearnerEvent(versionOneRecord(user, learner), ack);
        org.mockito.InOrder order = org.mockito.Mockito.inOrder(projections, ack);
        order.verify(projections).project(user, learner);
        order.verify(ack).acknowledge();
    }

    @Test
    void missingAggregateMetadataCannotMutateProjection() throws Exception {
        ConsumerRecord<String, String> valid = versionOneRecord(UUID.randomUUID(), UUID.randomUUID());
        ObjectMapper mapper = new ObjectMapper();
        var body = (com.fasterxml.jackson.databind.node.ObjectNode) mapper.readTree(valid.value());
        body.remove("aggregateType");
        ConsumerRecord<String, String> invalid = new ConsumerRecord<>(valid.topic(), 0, 0,
                "key", mapper.writeValueAsString(body));
        assertThatThrownBy(() -> consumer.onLearnerEvent(invalid, ack))
                .isInstanceOf(InvalidLearnerEventException.class);
        verify(projections, never()).project(any(), any());
        verify(ack, never()).acknowledge();
    }

    @Test
    void conflictingHeaderCannotMutateProjection() throws Exception {
        ConsumerRecord<String, String> record = versionOneRecord(UUID.randomUUID(), UUID.randomUUID());
        record.headers().add(KafkaHeaderConstants.EVENT_TYPE,
                "LearnerCreatedEvent".getBytes(StandardCharsets.UTF_8));
        assertThatThrownBy(() -> consumer.onLearnerEvent(record, ack))
                .isInstanceOf(InvalidLearnerEventException.class);
        verify(projections, never()).project(any(), any());
        verify(ack, never()).acknowledge();
    }

    private ConsumerRecord<String, String> versionOneRecord(UUID user, UUID learner) throws Exception {
        String json = new ObjectMapper().writeValueAsString(Map.of(
                "eventId", UUID.randomUUID(), "eventType", "LearnerCreated", "eventVersion", 1,
                "occurredAt", Instant.now().toString(), "producer", "learner-service",
                "correlationId", "consumer-contract-test", "aggregateType", "Learner",
                "aggregateId", learner, "payload", Map.of("userId", user, "learnerId", learner)));
        return new ConsumerRecord<>("education.learner.events", 0, 0, "key", json);
    }

    @Test
    void onLearnerEvent_ignoresUnrelatedEventTypes() {
        ConsumerRecord<String, String> record = new ConsumerRecord<>("education.learner.events", 0, 0, "key", "{}");
        record.headers().add(new RecordHeader(KafkaHeaderConstants.EVENT_TYPE,
                "SomeOtherEvent".getBytes(StandardCharsets.UTF_8)));

        consumer.onLearnerEvent(record, ack);

        verify(projections, never()).project(any(), any());
        verify(ack).acknowledge();
    }

    private ConsumerRecord<String, String> learnerCreatedRecord(UUID userId, UUID learnerId) {
        String json = """
                {"eventType":"LearnerCreatedEvent","payload":{"userId":"%s","learnerId":"%s"}}
                """.formatted(userId, learnerId);
        ConsumerRecord<String, String> record = new ConsumerRecord<>("education.learner.events", 0, 0, "key", json);
        record.headers().add(new RecordHeader(KafkaHeaderConstants.EVENT_TYPE,
                "LearnerCreatedEvent".getBytes(StandardCharsets.UTF_8)));
        return record;
    }
}

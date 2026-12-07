package com.chubb.claims_management.events;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaOutboxPublisherTest {
    @Mock
    private OutboxEventStore outbox;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Test
    void marksEventPublishedOnlyAfterKafkaAcknowledges() throws Exception {
        OutboxEvent event = pendingEvent();
        when(outbox.findPending()).thenReturn(List.of(event));
        CompletableFuture<SendResult<String, String>> acknowledged = CompletableFuture.completedFuture(null);
        when(kafkaTemplate.send("claims.lifecycle.v1", event.getAggregateId().toString(), event.getPayload()))
                .thenReturn(acknowledged);

        publisher().publishPending();

        verify(outbox).markPublished(eq(event.getId()), any(Instant.class));
        verify(outbox, never()).recordFailure(eq(event.getId()), any());
    }

    @Test
    void recordsFailedSendForRetry() throws Exception {
        OutboxEvent event = pendingEvent();
        when(outbox.findPending()).thenReturn(List.of(event));
        CompletableFuture<SendResult<String, String>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("broker unavailable"));
        when(kafkaTemplate.send("claims.lifecycle.v1", event.getAggregateId().toString(), event.getPayload()))
                .thenReturn(failed);

        publisher().publishPending();

        verify(outbox).recordFailure(event.getId(), "broker unavailable");
        verify(outbox, never()).markPublished(eq(event.getId()), any(Instant.class));
    }

    private KafkaOutboxPublisher publisher() {
        return new KafkaOutboxPublisher(outbox, kafkaTemplate, "claims.lifecycle.v1");
    }

    private OutboxEvent pendingEvent() {
        return new OutboxEvent(
                UUID.randomUUID(),
                UUID.randomUUID(),
                ClaimEventOutbox.EVENT_TYPE,
                "{\"eventId\":\"test\"}",
                Instant.parse("2026-12-07T10:00:00Z")
        );
    }
}

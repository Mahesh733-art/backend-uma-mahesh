package com.chubb.claims_management.events;

import org.apache.kafka.common.KafkaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(name = "claims.kafka.enabled", havingValue = "true")
public class KafkaOutboxPublisher {
    private static final Logger LOGGER = LoggerFactory.getLogger(KafkaOutboxPublisher.class);
    private static final long SEND_TIMEOUT_SECONDS = 10;

    private final OutboxEventStore outbox;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final String topic;

    public KafkaOutboxPublisher(
            OutboxEventStore outbox,
            KafkaTemplate<String, String> kafkaTemplate,
            @Value("${claims.kafka.topic}") String topic
    ) {
        this.outbox = outbox;
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${claims.kafka.poll-interval-ms:5000}")
    public void publishPending() {
        for (OutboxEvent event : outbox.findPending()) {
            try {
                kafkaTemplate.send(topic, event.getAggregateId().toString(), event.getPayload())
                        .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                outbox.markPublished(event.getId(), Instant.now());
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                LOGGER.error("Kafka send interrupted for outbox event {}", event.getId(), exception);
                return;
            } catch (ExecutionException | TimeoutException | KafkaException exception) {
                String error = failureMessage(exception);
                outbox.recordFailure(event.getId(), error);
                LOGGER.error("Kafka send failed for outbox event {}: {}", event.getId(), error);
            }
        }
    }

    private String failureMessage(Exception exception) {
        Throwable cause = exception instanceof ExecutionException && exception.getCause() != null
                ? exception.getCause()
                : exception;
        String message = cause.getMessage();
        return message == null || message.isBlank() ? cause.getClass().getSimpleName() : message;
    }
}

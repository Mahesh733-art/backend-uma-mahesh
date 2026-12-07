package com.chubb.claims_management.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@ConditionalOnProperty(name = "claims.kafka.enabled", havingValue = "true")
@EnableScheduling
public class KafkaOutboxConfiguration {
}

package com.chubb.claims.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Consumes claim events and creates the in-app notifications (only when Kafka is enabled). */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class NotificationConsumer {

    private final NotificationHandler handler;

    public NotificationConsumer(NotificationHandler handler) { this.handler = handler; }

    @KafkaListener(topics = "${app.kafka.topic}", groupId = "claims-notifications")
    public void onEvent(ClaimEvent event) { handler.handle(event); }
}

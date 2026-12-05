package com.chubb.claims.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Default (app.kafka.enabled=false): no broker needed. The event is handled in-process, inside the same DB
 * transaction as the status change, so the notification and the change commit or roll back together.
 */
@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class LocalClaimEventPublisher implements ClaimEventPublisher {

    private final NotificationHandler handler;

    public LocalClaimEventPublisher(NotificationHandler handler) { this.handler = handler; }

    @Override
    public void publish(ClaimEvent event) { handler.handle(event); }
}

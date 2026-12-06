package com.chubb.claims.events;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "false", matchIfMissing = true)
public class LocalClaimEventPublisher implements ClaimEventPublisher 
{

    private final NotificationHandler handler;

    public LocalClaimEventPublisher(NotificationHandler handler) { this.handler = handler; }

    @Override
    public void publish(ClaimEvent event) { handler.handle(event); }
}

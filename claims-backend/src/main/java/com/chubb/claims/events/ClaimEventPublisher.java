package com.chubb.claims.events;

public interface ClaimEventPublisher {
    void publish(ClaimEvent event);
}

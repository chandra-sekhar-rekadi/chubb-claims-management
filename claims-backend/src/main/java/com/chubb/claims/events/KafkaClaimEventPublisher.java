package com.chubb.claims.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
public class KafkaClaimEventPublisher implements ClaimEventPublisher
{

    private static final Logger log = LoggerFactory.getLogger(KafkaClaimEventPublisher.class);

    private final KafkaTemplate<String, ClaimEvent> kafka;
    private final String topic;

    public KafkaClaimEventPublisher(KafkaTemplate<String, ClaimEvent> kafka, @Value("${app.kafka.topic}") String topic)
    {
        this.kafka = kafka;
        this.topic = topic;
    }

    @Override
    public void publish(ClaimEvent event) 
    {
        Runnable send = () -> kafka.send(topic, event.claimId(), event).whenComplete((r, ex) -> {
            if (ex != null) { log.error("Could not publish {} for claim {}", event.type(), event.claimId(), ex); }
        });
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override public void afterCommit() { send.run(); }
            });
        } else {
            send.run();
        }
    }
}

package com.chubb.claims.events;

import java.time.Instant;

/**
 * One event = one person to tell. Kafka key is the claimId, so all events of a claim stay in order on one partition.
 */
public record ClaimEvent(ClaimEventType type, String claimId, Long notifyUserId, String message,
                         String status, Instant occurredAt) { }

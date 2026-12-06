package com.chubb.claims.events;

import java.time.Instant;

public record ClaimEvent(ClaimEventType type, String claimId, Long notifyUserId, String message,
                         String status, Instant occurredAt) { }

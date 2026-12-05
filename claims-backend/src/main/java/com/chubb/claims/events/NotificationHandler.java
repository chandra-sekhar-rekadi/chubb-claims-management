package com.chubb.claims.events;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Turns a claim event into a row in the notifications table. Used by both the local and the Kafka path. */
@Service
public class NotificationHandler {

    private final JdbcTemplate jdbc;

    public NotificationHandler(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @Transactional
    public void handle(ClaimEvent e) {
        String msg = e.message().length() > 500 ? e.message().substring(0, 497) + "..." : e.message();
        jdbc.update("INSERT INTO notifications (user_id, claim_id, message) VALUES (?, ?, ?)",
                e.notifyUserId(), e.claimId(), msg);
    }
}

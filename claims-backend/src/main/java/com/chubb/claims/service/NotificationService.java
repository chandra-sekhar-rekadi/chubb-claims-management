
package com.chubb.claims.service;

import com.chubb.claims.dto.WorkflowViews.NotificationItem;
import com.chubb.claims.dto.WorkflowViews.NotificationsView;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final JdbcTemplate jdbc;

    public NotificationService(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public NotificationsView forUser(long userId) {

        Long unread = jdbc.queryForObject(
                "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = 0",
                Long.class,
                userId
        );

        String sql = """
                SELECT notification_id, claim_id, message, is_read, created_on
                FROM (
                    SELECT notification_id, claim_id, message, is_read, created_on
                    FROM notifications
                    WHERE user_id = ?
                    ORDER BY created_on DESC, notification_id DESC
                )
                WHERE ROWNUM <= 50
                """;

        List<NotificationItem> items = jdbc.query(
                sql,
                (rs, i) -> new NotificationItem(
                        rs.getLong(1),
                        rs.getString(2),
                        rs.getString(3),
                        rs.getInt(4) == 1,
                        rs.getTimestamp(5).toLocalDateTime()
                ),
                userId
        );

        return new NotificationsView(unread == null ? 0 : unread, items);
    }

    @Transactional
    public void markRead(long userId, long notificationId) {
        jdbc.update(
                "UPDATE notifications SET is_read = 1 WHERE notification_id = ? AND user_id = ?",
                notificationId,
                userId
        );
    }

    @Transactional
    public void markAllRead(long userId) {
        jdbc.update(
                "UPDATE notifications SET is_read = 1 WHERE user_id = ? AND is_read = 0",
                userId
        );
    }
}

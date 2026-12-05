package com.chubb.claims.web;

import com.chubb.claims.dto.WorkflowViews.NotificationsView;
import com.chubb.claims.service.NotificationService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Notifications for the logged-in user (claimant or staff). */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notifications;
    private final CurrentUser current;

    public NotificationController(NotificationService notifications, CurrentUser current) {
        this.notifications = notifications;
        this.current = current;
    }

    @GetMapping
    public NotificationsView list(@RequestAttribute("username") String username) {
        return notifications.forUser(current.of(username).getUserId());
    }

    @PostMapping("/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void read(@RequestAttribute("username") String username, @PathVariable long id) {
        notifications.markRead(current.of(username).getUserId(), id);
    }

    @PostMapping("/read-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void readAll(@RequestAttribute("username") String username) {
        notifications.markAllRead(current.of(username).getUserId());
    }
}

package com.campusresearchx.crx.notifications;

import com.campusresearchx.crx.common.ResourceNotFoundException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public List<NotificationDtos.View> findAll(Authentication authentication) {
        return notificationService.findAllForCurrentUser(authentication.getName()).stream()
                .map(NotificationDtos::from).toList();
    }

    @GetMapping("/unread-count")
    public long unreadCount(Authentication authentication) {
        return notificationService.unreadCount(authentication.getName());
    }

    @PostMapping("/{id}/read")
    public NotificationDtos.View markRead(@PathVariable Long id, Authentication authentication) {
        return NotificationDtos.from(notificationService.markRead(authentication.getName(), id));
    }

    @PostMapping("/read-all")
    public int markAllRead(Authentication authentication) {
        return notificationService.markAllRead(authentication.getName());
    }

    @PostMapping("/generate-reminders")
    @PreAuthorize("hasAnyRole('SUPER_ADMIN','RESEARCH_DIRECTOR','RESEARCH_COORDINATOR')")
    public int generateReminders() {
        return notificationService.generateReminders();
    }
}

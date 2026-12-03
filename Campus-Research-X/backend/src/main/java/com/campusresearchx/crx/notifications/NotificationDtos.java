package com.campusresearchx.crx.notifications;

import com.campusresearchx.crx.common.DomainEnums.NotificationType;
import java.time.Instant;
import java.time.LocalDate;

public final class NotificationDtos {

    private NotificationDtos() {
    }

    public record View(Long id, String title, String message, NotificationType type, boolean read,
                       LocalDate dueDate, String relatedEntityType, String relatedEntityId, Instant createdAt) {
    }

    public static View from(Notification notification) {
        return new View(notification.id, notification.title, notification.message, notification.type,
                notification.read, notification.dueDate, notification.relatedEntityType,
                notification.relatedEntityId, notification.createdAt);
    }
}

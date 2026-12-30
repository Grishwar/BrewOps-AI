
package com.brewops.backend.service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            SimpMessagingTemplate messagingTemplate) {

        this.messagingTemplate = messagingTemplate;
    }

    /**
     * Send a notification to a specific authenticated user.
     */
    public void sendToUser(
            String email,
            String title,
            String message,
            String type) {

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException(
                    "User email cannot be empty");
        }

        Map<String, Object> notification =
                createNotification(title, message, type);

        messagingTemplate.convertAndSendToUser(
                email,
                "/queue/notifications",
                notification
        );
    }

    /**
     * Send a notification to multiple users.
     */
    public void sendToUsers(
            List<String> emails,
            String title,
            String message,
            String type) {

        if (emails == null || emails.isEmpty()) {
            return;
        }

        for (String email : emails) {

            if (email != null && !email.isBlank()) {
                sendToUser(email, title, message, type);
            }
        }
    }

    /**
     * Send a notification to a shared topic.
     * Use only for information intended for every subscriber.
     */
    public void sendToTopic(
            String topic,
            String title,
            String message,
            String type) {

        if (topic == null || topic.isBlank()) {
            throw new IllegalArgumentException(
                    "Topic cannot be empty");
        }

        messagingTemplate.convertAndSend(
        "/topic/" + topic,
        (Object) createNotification(title, message, type)
);
    }

    /**
     * Build a standard notification payload.
     */
    private Map<String, Object> createNotification(
            String title,
            String message,
            String type) {

        Map<String, Object> notification = new HashMap<>();

        notification.put("title", title);
        notification.put("message", message);
        notification.put("type", type);
        notification.put("timestamp", LocalDateTime.now());

        return notification;
    }
}

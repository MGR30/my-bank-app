package ru.yandex.practicum.notifications.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    public void notify(String message) {
        if (message == null || message.isBlank()) {
            log.warn("Received empty notification, ignoring");
            return;
        }
        log.info("[NOTIFICATION] {}", message);
    }
}
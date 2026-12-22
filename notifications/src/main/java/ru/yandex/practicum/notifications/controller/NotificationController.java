package ru.yandex.practicum.notifications.controller;

import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.notifications.controller.dto.NotificationRequest;
import ru.yandex.practicum.notifications.service.NotificationService;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService service;

    public NotificationController(NotificationService service) {
        this.service = service;
    }

    @PostMapping
    public void send(@RequestBody NotificationRequest request) {
        service.notify(request.message());
    }
}
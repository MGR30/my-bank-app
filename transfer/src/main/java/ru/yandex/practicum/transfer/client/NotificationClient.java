package ru.yandex.practicum.transfer.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class NotificationClient {

    private static final Logger log = LoggerFactory.getLogger(NotificationClient.class);

    private final RestClient restClient;

    public NotificationClient(@Qualifier("notificationsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @CircuitBreaker(name = "notificationClient", fallbackMethod = "sendFallback")
    public void send(String message) {
        restClient.post()
                .uri("/api/notifications")
                .body(new NotificationRequest(message))
                .retrieve()
                .toBodilessEntity();
    }

    private void sendFallback(String message, Throwable ex) {
        log.warn("Notification service unavailable, message='{}': {}", message, ex.getMessage());
    }

    record NotificationRequest(String message) {}
}
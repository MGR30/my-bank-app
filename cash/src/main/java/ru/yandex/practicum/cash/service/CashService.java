package ru.yandex.practicum.cash.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.cash.client.AccountClient;
import ru.yandex.practicum.cash.client.NotificationClient;

@Service
public class CashService {

    private static final Logger log = LoggerFactory.getLogger(CashService.class);

    private final AccountClient accountClient;
    private final NotificationClient notificationClient;

    public CashService(AccountClient accountClient, NotificationClient notificationClient) {
        this.accountClient = accountClient;
        this.notificationClient = notificationClient;
    }

    public void process(String login, int value, String action) {
        if ("GET".equals(action)) {
            accountClient.changeSum(login, -value);
            sendNotificationSafely("Cash withdrawn: " + value);
        } else {
            accountClient.changeSum(login, value);
            sendNotificationSafely("Cash deposited: " + value);
        }
    }

    private void sendNotificationSafely(String message) {
        try {
            notificationClient.send(message);
        } catch (Exception e) {
            log.warn("Failed to send notification '{}': {}", message, e.getMessage());
        }
    }
}
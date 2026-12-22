package ru.yandex.practicum.transfer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import ru.yandex.practicum.transfer.client.AccountClient;
import ru.yandex.practicum.transfer.client.NotificationClient;

@Service
public class TransferService {

    private static final Logger log = LoggerFactory.getLogger(TransferService.class);

    private final AccountClient accountClient;
    private final NotificationClient notificationClient;

    public TransferService(AccountClient accountClient,
                           NotificationClient notificationClient) {
        this.accountClient = accountClient;
        this.notificationClient = notificationClient;
    }

    public void transfer(String fromLogin, String toLogin, int value, String requestId) {
        if (value <= 0) {
            throw new IllegalArgumentException("Сумма перевода должна быть положительной");
        }
        if (fromLogin.equals(toLogin)) {
            throw new IllegalArgumentException("Нельзя перевести самому себе");
        }
        if (!StringUtils.hasText(requestId)) {
            throw new IllegalArgumentException("Идентификатор перевода обязателен");
        }

        accountClient.transfer(requestId, fromLogin, toLogin, value);

        sendNotificationSafely(
                "Перевод %d руб. от %s к %s".formatted(value, fromLogin, toLogin));
    }

    private void sendNotificationSafely(String message) {
        try {
            notificationClient.send(message);
        } catch (Exception e) {
            log.warn("Failed to send notification '{}': {}", message, e.getMessage());
        }
    }

    public static class InsufficientFundsException extends RuntimeException {
        public InsufficientFundsException(String message) {
            super(message);
        }
    }
}

package ru.yandex.practicum.transfer.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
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

    public void transfer(String fromLogin, String toLogin, int value) {
        if (value <= 0) {
            throw new IllegalArgumentException("Сумма перевода должна быть положительной");
        }
        if (fromLogin.equals(toLogin)) {
            throw new IllegalArgumentException("Нельзя перевести самому себе");
        }

        int fromSum = accountClient.getSum(fromLogin);
        if (fromSum < value) {
            throw new InsufficientFundsException("Недостаточно средств на счету");
        }

        accountClient.changeSum(fromLogin, -value);
        try {
            accountClient.changeSum(toLogin, value);
        } catch (Exception e) {
            try {
                accountClient.changeSum(fromLogin, value);
            } catch (Exception rollbackEx) {
                log.error("КРИТИЧНО: не удалось откатить списание для {}", fromLogin, rollbackEx);
            }
            throw new IllegalStateException("Перевод не выполнен, средства возвращены", e);
        }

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
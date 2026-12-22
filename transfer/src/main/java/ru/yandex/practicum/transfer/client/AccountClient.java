package ru.yandex.practicum.transfer.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

@Component
public class AccountClient {

    private static final Logger log = LoggerFactory.getLogger(AccountClient.class);
    private static final int MAX_ATTEMPTS = 2;

    private final RestClient restClient;

    public AccountClient(@Qualifier("accountsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @CircuitBreaker(name = "accountsClient", fallbackMethod = "transferFallback")
    public void transfer(String requestId, String fromLogin, String toLogin, int value) {
        ResourceAccessException lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                restClient.post()
                        .uri("/api/accounts/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(new TransferOperationRequest(requestId, fromLogin, toLogin, value))
                        .retrieve()
                        .toBodilessEntity();
                return;
            } catch (ResourceAccessException e) {
                lastError = e;
                log.warn("Потерян ответ accounts при переводе {} (попытка {}/{}): {}",
                        requestId, attempt, MAX_ATTEMPTS, e.getMessage());
            }
        }
        throw lastError;
    }

    private void transferFallback(String requestId, String fromLogin, String toLogin, int value, Throwable ex) {
        if (ex instanceof HttpClientErrorException httpEx) {
            throw httpEx;
        }
        throw new IllegalStateException(
                "Результат перевода не подтверждён: сервис аккаунтов недоступен. "
                        + "Повторите запрос с тем же идентификатором перевода", ex);
    }

    public record TransferOperationRequest(String requestId, String fromLogin, String toLogin, int value) {
    }
}

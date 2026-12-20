package ru.yandex.practicum.transfer.client;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class AccountClient {

    private final RestClient restClient;

    public AccountClient(@Qualifier("accountsRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    @CircuitBreaker(name = "accountsClient", fallbackMethod = "changeSumFallback")
    public void changeSum(String login, int delta) {
        restClient.post()
                .uri("/api/accounts/{login}/sum?delta={delta}", login, delta)
                .retrieve()
                .toBodilessEntity();
    }

    private void changeSumFallback(String login, int delta, Throwable ex) {
        // 4xx (например, «недостаточно средств») не считаем сбоем сервиса — пробрасываем как есть
        if (ex instanceof HttpClientErrorException httpEx) {
            throw httpEx;
        }
        throw new IllegalStateException("Accounts service unavailable", ex);
    }

    @CircuitBreaker(name = "accountsClient", fallbackMethod = "getSumFallback")
    public int getSum(String login) {
        AccountResponse resp = restClient.get()
                .uri("/api/accounts/{login}/sum", login)
                .retrieve()
                .body(AccountResponse.class);
        return resp == null ? 0 : resp.sum();
    }

    private int getSumFallback(String login, Throwable ex) {
        if (ex instanceof HttpClientErrorException httpEx) {
            throw httpEx;
        }
        throw new IllegalStateException("Accounts service unavailable", ex);
    }

    public record AccountResponse(String login, String name, String birthdate, int sum) {}
}
package ru.yandex.practicum.transfer.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpClientErrorException;
import ru.yandex.practicum.transfer.client.AccountClient;
import ru.yandex.practicum.transfer.client.NotificationClient;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TransferServiceTest {

    @Mock
    private AccountClient accountClient;

    @Mock
    private NotificationClient notificationClient;

    private TransferService transferService;

    @BeforeEach
    void setUp() {
        transferService = new TransferService(accountClient, notificationClient);
    }

    @Test
    void successfulTransferDelegatesToAccountsAsSingleOperation() {
        transferService.transfer("ivanov", "petrov", 300, "req-1");

        verify(accountClient).transfer("req-1", "ivanov", "petrov", 300);
        verify(notificationClient).send("Перевод 300 руб. от ivanov к petrov");
    }

    @Test
    void insufficientFundsFromAccountsPropagatesAndDoesNotNotify() {
        HttpClientErrorException error = HttpClientErrorException.create(
                HttpStatus.BAD_REQUEST, "Bad Request", null, null, null);
        doThrow(error).when(accountClient).transfer("req-1", "ivanov", "petrov", 500);

        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 500, "req-1"))
                .isSameAs(error);

        verify(notificationClient, never()).send(anyString());
    }

    @Test
    void rejectsZeroOrNegativeAmount() {
        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 0, "req-1"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", -10, "req-1"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(accountClient, never()).transfer(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void rejectsSelfTransfer() {
        assertThatThrownBy(() -> transferService.transfer("ivanov", "ivanov", 100, "req-1"))
                .isInstanceOf(IllegalArgumentException.class);
        verify(accountClient, never()).transfer(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void rejectsBlankRequestId() {
        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 100, " "))
                .isInstanceOf(IllegalArgumentException.class);
        verify(accountClient, never()).transfer(anyString(), anyString(), anyString(), anyInt());
    }

    @Test
    void unavailableAccountsDoesNotClaimThatMoneyWasReturned() {
        doThrow(new IllegalStateException("Результат перевода не подтверждён"))
                .when(accountClient).transfer("req-1", "ivanov", "petrov", 300);

        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 300, "req-1"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("не подтверждён")
                .hasMessageNotContaining("возвращены");

        verify(notificationClient, never()).send(anyString());
    }

    @Test
    void notificationFailureDoesNotBreakTransfer() {
        lenient().doThrow(new RuntimeException("notification down"))
                .when(notificationClient).send(anyString());

        assertThatCode(() -> transferService.transfer("ivanov", "petrov", 100, "req-1"))
                .doesNotThrowAnyException();

        verify(accountClient).transfer("req-1", "ivanov", "petrov", 100);
    }
}

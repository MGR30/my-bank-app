package ru.yandex.practicum.transfer.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import static org.mockito.Mockito.when;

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
    void successfulTransfer() {
        when(accountClient.getSum("ivanov")).thenReturn(1000);

        transferService.transfer("ivanov", "petrov", 300);

        verify(accountClient).changeSum("ivanov", -300);
        verify(accountClient).changeSum("petrov", 300);
        verify(notificationClient).send(anyString());
    }

    @Test
    void insufficientFundsRejectsTransfer() {
        when(accountClient.getSum("ivanov")).thenReturn(100);

        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 500))
                .isInstanceOf(TransferService.InsufficientFundsException.class);

        verify(accountClient, never()).changeSum(anyString(), anyInt());
    }

    @Test
    void rejectsZeroOrNegativeAmount() {
        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", -10))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsSelfTransfer() {
        assertThatThrownBy(() -> transferService.transfer("ivanov", "ivanov", 100))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void compensatesOnSecondChangeSumFailure() {
        when(accountClient.getSum("ivanov")).thenReturn(1000);

        // lenient(): вызовы changeSum("ivanov", -300) и changeSum("ivanov", 300)
        // намеренно не совпадают со стабом — это ожидаемо в этом сценарии
        lenient().doThrow(new RuntimeException("second failed"))
                .when(accountClient).changeSum("petrov", 300);

        assertThatThrownBy(() -> transferService.transfer("ivanov", "petrov", 300))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("средства возвращены");

        verify(accountClient).changeSum("ivanov", -300);
        verify(accountClient).changeSum("petrov", 300);
        verify(accountClient).changeSum("ivanov", 300);
    }

    @Test
    void notificationFailureDoesNotBreakTransfer() {
        when(accountClient.getSum("ivanov")).thenReturn(1000);
        lenient().doThrow(new RuntimeException("notification down"))
                .when(notificationClient).send(anyString());

        assertThatCode(() -> transferService.transfer("ivanov", "petrov", 100))
                .doesNotThrowAnyException();
    }
}
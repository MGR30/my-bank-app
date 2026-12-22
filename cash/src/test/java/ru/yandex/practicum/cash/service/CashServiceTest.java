package ru.yandex.practicum.cash.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.cash.client.AccountClient;
import ru.yandex.practicum.cash.client.NotificationClient;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class CashServiceTest {

    @Mock
    private AccountClient accountClient;

    @Mock
    private NotificationClient notificationClient;

    @InjectMocks
    private CashService cashService;

    @Test
    void depositChangesSumAndNotifies() {
        cashService.process("ivanov", 100, "PUT");

        verify(accountClient).changeSum("ivanov", 100);
        verify(notificationClient).send("Cash deposited: 100");
    }

    @Test
    void withdrawChangesSumAndNotifies() {
        cashService.process("ivanov", 100, "GET");

        verify(accountClient).changeSum("ivanov", -100);
        verify(notificationClient).send("Cash withdrawn: 100");
    }

    @Test
    void notificationFailureDoesNotBreakDeposit() {
        doThrow(new RuntimeException("down"))
                .when(notificationClient).send(anyString());

        assertThatCode(() -> cashService.process("ivanov", 100, "PUT"))
                .doesNotThrowAnyException();

        verify(accountClient).changeSum("ivanov", 100);
    }

    @Test
    void accountClientFailurePropagates() {
        doThrow(new RuntimeException("accounts down"))
                .when(accountClient).changeSum(anyString(), anyInt());

        assertThatThrownBy(() -> cashService.process("ivanov", 100, "PUT"))
                .isInstanceOf(RuntimeException.class);

        verify(notificationClient, never()).send(anyString());
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> cashService.process("ivanov", 0, "PUT"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> cashService.process("ivanov", -100, "GET"))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(accountClient, notificationClient);
    }

    @Test
    void rejectsUnknownAction() {
        assertThatThrownBy(() -> cashService.process("ivanov", 100, "UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(accountClient, notificationClient);
    }
}
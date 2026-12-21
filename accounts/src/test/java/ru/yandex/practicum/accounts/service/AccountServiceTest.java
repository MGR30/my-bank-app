package ru.yandex.practicum.accounts.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.yandex.practicum.accounts.client.NotificationClient;
import ru.yandex.practicum.accounts.model.Account;
import ru.yandex.practicum.accounts.repository.AccountRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository repository;

    @Mock
    private NotificationClient notificationClient;

    private AccountService service;

    private Account account;

    @BeforeEach
    void setUp() {
        // Явно передаём моки в конструктор — не полагаемся на @InjectMocks
        service = new AccountService(repository, notificationClient);

        account = new Account();
        account.setLogin("ivanov");
        account.setName("Иванов Иван");
        account.setBirthdate(LocalDate.of(1990, 1, 1));
        account.setSum(1000);
    }

    @Test
    void getByLoginReturnsAccount() {
        when(repository.findById("ivanov")).thenReturn(Optional.of(account));

        Account result = service.getByLogin("ivanov");

        assertThat(result).isSameAs(account);
    }

    @Test
    void getByLoginThrowsWhenMissing() {
        when(repository.findById("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getByLogin("unknown"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void changeSumDeposits() {
        when(repository.findById("ivanov")).thenReturn(Optional.of(account));

        service.changeSum("ivanov", 500);

        assertThat(account.getSum()).isEqualTo(1500);
        verify(repository).save(account);
    }

    @Test
    void changeSumWithdraws() {
        when(repository.findById("ivanov")).thenReturn(Optional.of(account));

        service.changeSum("ivanov", -300);

        assertThat(account.getSum()).isEqualTo(700);
        verify(repository).save(account);
    }

    @Test
    void changeSumRejectsNegativeBalance() {
        when(repository.findById("ivanov")).thenReturn(Optional.of(account));

        assertThatThrownBy(() -> service.changeSum("ivanov", -2000))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Недостаточно");

        verify(repository, never()).save(any());
    }

    @Test
    void updateAccountSavesAndNotifies() {
        when(repository.findById("ivanov")).thenReturn(Optional.of(account));
        LocalDate newBirthdate = LocalDate.of(1985, 5, 5);

        service.updateAccount("ivanov", "Новое Имя", newBirthdate);

        assertThat(account.getName()).isEqualTo("Новое Имя");
        assertThat(account.getBirthdate()).isEqualTo(newBirthdate);
        verify(repository).save(account);
        verify(notificationClient).send("Account updated for ivanov");
    }

    @Test
    void updateAccountToleratesNotificationFailure() {
        when(repository.findById("ivanov")).thenReturn(Optional.of(account));
        doThrow(new RuntimeException("notification down"))
                .when(notificationClient).send(anyString());

        assertThatCode(() -> service.updateAccount("ivanov", "Имя", LocalDate.of(1985, 5, 5)))
                .doesNotThrowAnyException();

        verify(repository).save(account);
    }

    @Test
    void updateAccountRejectsBlankName() {
        assertThatThrownBy(() -> service.updateAccount("ivanov", "   ", LocalDate.of(1985, 5, 5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Фамилия и имя обязательны");
        verify(repository, never()).save(any());
    }

    @Test
    void updateAccountRejectsUnderage() {
        assertThatThrownBy(() -> service.updateAccount("ivanov", "Иванов Иван",
                LocalDate.now().minusYears(10)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("старше 18");
        verify(repository, never()).save(any());
    }

    @Test
    void getOtherAccountsExcludesCurrent() {
        Account other = new Account();
        other.setLogin("petrov");
        other.setName("Петров Пётр");
        other.setSum(500);
        when(repository.findAll()).thenReturn(List.of(account, other));

        List<Account> result = service.getOtherAccounts("ivanov");

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getLogin()).isEqualTo("petrov");
    }
}
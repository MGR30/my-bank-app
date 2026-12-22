package ru.yandex.practicum.accounts.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import ru.yandex.practicum.accounts.client.NotificationClient;
import ru.yandex.practicum.accounts.model.Account;
import ru.yandex.practicum.accounts.model.TransferOperation;
import ru.yandex.practicum.accounts.repository.AccountRepository;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;

@Service
public class AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private final AccountRepository repository;
    private final NotificationClient notificationClient;

    public AccountService(AccountRepository repository, NotificationClient notificationClient) {
        this.repository = repository;
        this.notificationClient = notificationClient;
    }

    public Account getByLogin(String login) {
        return repository.findById(login)
                .orElseThrow(() -> new IllegalArgumentException("Account not found: " + login));
    }

    public List<Account> getOtherAccounts(String currentLogin) {
        return repository.findAll().stream()
                .filter(a -> !a.getLogin().equals(currentLogin))
                .toList();
    }

    @Transactional
    public Account updateAccount(String login, String name, LocalDate birthdate) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Фамилия и имя обязательны");
        }
        if (birthdate == null || Period.between(birthdate, LocalDate.now()).getYears() < 18) {
            throw new IllegalArgumentException("Возраст должен быть старше 18 лет");
        }
        Account account = getByLogin(login);
        account.setName(name.trim());
        account.setBirthdate(birthdate);
        repository.save(account);
        try {
            notificationClient.send("Account updated for " + login);
        } catch (Exception e) {
            log.warn("Notification failed: {}", e.getMessage());
        }

        return account;
    }

    @Transactional
    public void changeSum(String login, int delta) {
        int updated = repository.changeSumIfEnough(login, delta);
        if (updated == 0) {
            if (!repository.existsById(login)) {
                throw new IllegalArgumentException("Account not found: " + login);
            }
            throw new IllegalArgumentException("Недостаточно средств на счету");
        }
    }

    @Transactional
    public void transfer(String requestId, String fromLogin, String toLogin, int value) {
        if (!StringUtils.hasText(requestId)) {
            throw new IllegalArgumentException("Идентификатор перевода обязателен");
        }
        if (value <= 0) {
            throw new IllegalArgumentException("Сумма перевода должна быть положительной");
        }
        if (!StringUtils.hasText(fromLogin) || !StringUtils.hasText(toLogin)) {
            throw new IllegalArgumentException("Укажите счёт отправителя и получателя");
        }
        if (fromLogin.equals(toLogin)) {
            throw new IllegalArgumentException("Нельзя перевести самому себе");
        }

        int inserted = repository.insertTransferIfAbsent(requestId, fromLogin, toLogin, value);
        if (inserted == 0) {
            TransferOperation existing = repository.findTransfer(requestId)
                    .orElseThrow(() -> new IllegalStateException(
                            "Не удалось определить статус перевода " + requestId));
            if (!existing.matches(fromLogin, toLogin, value)) {
                throw new IllegalArgumentException(
                        "Идентификатор перевода уже использован с другими параметрами");
            }
            return;
        }

        int debited = repository.changeSumIfEnough(fromLogin, -value);
        if (debited == 0) {
            if (!repository.existsById(fromLogin)) {
                throw new IllegalArgumentException("Account not found: " + fromLogin);
            }
            throw new IllegalArgumentException("Недостаточно средств на счету");
        }

        int credited = repository.changeSumIfEnough(toLogin, value);
        if (credited == 0) {
            throw new IllegalArgumentException("Account not found: " + toLogin);
        }
    }
}

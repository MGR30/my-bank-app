package ru.yandex.practicum.accounts.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.yandex.practicum.accounts.controller.dto.AccountDto;
import ru.yandex.practicum.accounts.controller.dto.AccountUpdateRequest;
import ru.yandex.practicum.accounts.model.Account;
import ru.yandex.practicum.accounts.service.AccountService;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService service;

    public AccountController(AccountService service) {
        this.service = service;
    }

    @GetMapping("/me")
    public AccountDto getMe() {
        String login = currentLogin();
        Account a = service.getByLogin(login);
        return new AccountDto(a.getLogin(), a.getName(), a.getBirthdate().toString(), a.getSum());
    }

    @GetMapping("/{login}/sum")
    public Map<String, Integer> getSum(@PathVariable String login) {
        return Map.of("sum", service.getByLogin(login).getSum());
    }

    @PostMapping("/me")
    public void updateMe(@RequestBody AccountUpdateRequest request) {
        String login = currentLogin();
        service.updateAccount(login, request.name(), request.birthdate());
    }

    @GetMapping("/others")
    public List<AccountDto> getOthers() {
        String login = currentLogin();
        return service.getOtherAccounts(login).stream()
                .map(a -> new AccountDto(a.getLogin(), a.getName(), null, 0))
                .toList();
    }

    @PostMapping("/{login}/sum")
    public void changeSum(@PathVariable String login, @RequestParam int delta) {
        try {
            service.changeSum(login, delta);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private String currentLogin() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return jwt.getClaimAsString("preferred_username");
    }
}
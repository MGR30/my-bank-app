package ru.yandex.practicum.accounts.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import ru.yandex.practicum.accounts.controller.dto.AccountDto;
import ru.yandex.practicum.accounts.controller.dto.AccountTransferRequest;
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
        Jwt jwt = currentJwt();
        String userLogin = jwt.getClaimAsString("preferred_username");
        if (StringUtils.hasText(userLogin) && !userLogin.equals(login)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Доступ к сумме чужого счёта запрещён");
        }
        return Map.of("sum", service.getByLogin(login).getSum());
    }

    @PostMapping("/me")
    public void updateMe(@RequestBody AccountUpdateRequest request) {
        String login = currentLogin();
        try {
            service.updateAccount(login, request.name(), request.birthdate());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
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
        requireServiceToken("Изменение суммы доступно только внутренним сервисам");
        try {
            service.changeSum(login, delta);
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    @PostMapping("/transfer")
    public void transfer(@RequestBody AccountTransferRequest request) {
        requireServiceToken("Перевод доступен только внутренним сервисам");
        try {
            service.transfer(request.requestId(), request.fromLogin(), request.toLogin(), request.value());
        } catch (IllegalArgumentException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage());
        }
    }

    private void requireServiceToken(String message) {
        Jwt jwt = currentJwt();
        if (StringUtils.hasText(jwt.getClaimAsString("preferred_username"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, message);
        }
    }

    private Jwt currentJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Требуется JWT-аутентификация");
        }
        return jwt;
    }

    private String currentLogin() {
        return currentJwt().getClaimAsString("preferred_username");
    }
}
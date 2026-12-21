package ru.yandex.practicum.cash.controller;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.server.ResponseStatusException;
import ru.yandex.practicum.cash.controller.dto.CashRequest;
import ru.yandex.practicum.cash.service.CashService;

@RestController
@RequestMapping("/api/cash")
public class CashController {

    private final CashService service;

    public CashController(CashService service) {
        this.service = service;
    }

    @PostMapping
    public void process(@RequestBody CashRequest request) {
        String login = currentLogin();
        try {
            service.process(login, request.value(), request.action());
        } catch (HttpClientErrorException ex) {
            throw new ResponseStatusException(ex.getStatusCode(), extractMessage(ex));
        } catch (IllegalStateException ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, ex.getMessage());
        }
    }

    private String extractMessage(HttpClientErrorException ex) {
        String body = ex.getResponseBodyAsString();
        return !body.isBlank() ? body : ex.getStatusText();
    }

    private String currentLogin() {
        Jwt jwt = (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return jwt.getClaimAsString("preferred_username");
    }
}
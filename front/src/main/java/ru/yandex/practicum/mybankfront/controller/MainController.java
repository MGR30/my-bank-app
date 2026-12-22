package ru.yandex.practicum.mybankfront.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.yandex.practicum.mybankfront.controller.dto.AccountDto;
import ru.yandex.practicum.mybankfront.controller.dto.AccountUpdateRequest;
import ru.yandex.practicum.mybankfront.controller.dto.CashRequest;
import ru.yandex.practicum.mybankfront.controller.dto.TransferRequest;

import java.time.LocalDate;
import java.time.Period;
import java.util.List;
import java.util.UUID;

@Controller
public class MainController {

    private final RestClient gateway;
    private final ObjectMapper objectMapper;

    public MainController(RestClient gateway, ObjectMapper objectMapper) {
        this.gateway = gateway;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String index(@RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient client,
                        Model model) {
        String bearer = "Bearer " + client.getAccessToken().getTokenValue();
        try {
            AccountDto account = gateway.get()
                    .uri("/api/accounts/me")
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .retrieve()
                    .body(AccountDto.class);

            List<AccountDto> others = gateway.get()
                    .uri("/api/accounts/others")
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});

            if (account != null) {
                model.addAttribute("name", account.name());
                model.addAttribute("birthdate", account.birthdate());
                model.addAttribute("sum", account.sum());
            }
            model.addAttribute("accounts", others != null ? others : List.of());
        } catch (Exception e) {
            model.addAttribute("errors", List.of("Ошибка загрузки данных: " + extractErrorMessage(e)));
        }
        if (!model.containsAttribute("transferRequestId")) {
            model.addAttribute("transferRequestId", UUID.randomUUID().toString());
        }
        return "main";
    }

    @PostMapping("/account")
    public String updateAccount(@RequestParam String name,
                                @RequestParam String birthdate,
                                @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient client,
                                RedirectAttributes ra) {
        String bearer = "Bearer " + client.getAccessToken().getTokenValue();
        try {
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("Фамилия и имя обязательны");
            }
            LocalDate birth;
            try {
                birth = LocalDate.parse(birthdate);
            } catch (Exception ex) {
                throw new IllegalArgumentException("Некорректная дата рождения");
            }
            if (Period.between(birth, LocalDate.now()).getYears() < 18) {
                throw new IllegalArgumentException("Возраст должен быть старше 18 лет");
            }
            gateway.post()
                    .uri("/api/accounts/me")
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .body(new AccountUpdateRequest(name, birth))
                    .retrieve()
                    .toBodilessEntity();
            ra.addFlashAttribute("info", "Данные сохранены");
        } catch (Exception e) {
            ra.addFlashAttribute("errors", List.of(extractErrorMessage(e)));
        }
        return "redirect:/";
    }

    @PostMapping("/cash")
    public String cash(@RequestParam int value,
                       @RequestParam String action,
                       @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient client,
                       RedirectAttributes ra) {
        String bearer = "Bearer " + client.getAccessToken().getTokenValue();
        try {
            gateway.post()
                    .uri("/api/cash")
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .body(new CashRequest(value, action))
                    .retrieve()
                    .toBodilessEntity();
            ra.addFlashAttribute("info",
                    "GET".equals(action) ? "Снято " + value + " руб." : "Положено " + value + " руб.");
        } catch (Exception e) {
            ra.addFlashAttribute("errors", List.of("Операция не выполнена: " + extractErrorMessage(e)));
        }
        return "redirect:/";
    }

    @PostMapping("/transfer")
    public String transfer(@RequestParam String login,
                           @RequestParam int value,
                           @RequestParam(required = false) String requestId,
                           @RegisteredOAuth2AuthorizedClient("keycloak") OAuth2AuthorizedClient client,
                           RedirectAttributes ra) {
        String bearer = "Bearer " + client.getAccessToken().getTokenValue();
        String idempotencyKey = (requestId == null || requestId.isBlank())
                ? UUID.randomUUID().toString()
                : requestId;
        try {
            gateway.post()
                    .uri("/api/transfer")
                    .header(HttpHeaders.AUTHORIZATION, bearer)
                    .body(new TransferRequest(login, value, idempotencyKey))
                    .retrieve()
                    .toBodilessEntity();
            ra.addFlashAttribute("info", "Перевод " + value + " руб. пользователю " + login);
        } catch (Exception e) {
            ra.addFlashAttribute("transferRequestId", idempotencyKey);
            ra.addFlashAttribute("errors", List.of("Перевод не выполнен: " + extractErrorMessage(e)));
        }
        return "redirect:/";
    }

    private String extractErrorMessage(Exception e) {
        if (e instanceof RestClientResponseException responseEx) {
            String body = responseEx.getResponseBodyAsString();
            String message = extractMessageFromJson(body);
            if (message != null) {
                return message;
            }
            if (responseEx.getStatusText() != null && !responseEx.getStatusText().isBlank()) {
                return responseEx.getStatusText();
            }
        }
        return e.getMessage();
    }

    private String extractMessageFromJson(String body) {
        if (body == null || body.isBlank()) {
            return null;
        }
        try {
            JsonNode node = objectMapper.readTree(body);
            for (String field : new String[]{"message", "error"}) {
                JsonNode value = node.get(field);
                if (value != null && value.isTextual() && !value.asText().isBlank()) {
                    String text = value.asText();
                    if (text.startsWith("{") && text.endsWith("}")) {
                        String nested = extractMessageFromJson(text);
                        return nested != null ? nested : text;
                    }
                    return text;
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
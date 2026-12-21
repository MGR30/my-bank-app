package ru.yandex.practicum.accounts.controller;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.accounts.client.NotificationClient;
import ru.yandex.practicum.accounts.model.Account;
import ru.yandex.practicum.accounts.repository.AccountRepository;
import ru.yandex.practicum.accounts.service.AccountService;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AccountController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = {
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.cloud.consul.config.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9999/dummy",
        "spring.security.oauth2.client.registration.keycloak.client-id=test",
        "spring.security.oauth2.client.registration.keycloak.client-secret=test",
        "spring.security.oauth2.client.registration.keycloak.authorization-grant-type=client_credentials",
        "spring.security.oauth2.client.provider.keycloak.token-uri=http://localhost:9999/token",
        "spring.jpa.hibernate.ddl-auto=none"
})
class AccountControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;

    @MockitoBean
    private AccountRepository accountRepository;

    @MockitoBean
    private NotificationClient notificationClient;

    @BeforeEach
    void setUp() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("preferred_username", "ivanov")
                .build();
        SecurityContextHolder.getContext()
                .setAuthentication(new JwtAuthenticationToken(jwt));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getMeReturnsCurrentAccount() throws Exception {
        Account account = new Account();
        account.setLogin("ivanov");
        account.setName("Иванов Иван");
        account.setBirthdate(LocalDate.of(1990, 1, 1));
        account.setSum(1000);

        when(accountService.getByLogin("ivanov")).thenReturn(account);

        mockMvc.perform(get("/api/accounts/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value("ivanov"))
                .andExpect(jsonPath("$.name").value("Иванов Иван"))
                .andExpect(jsonPath("$.sum").value(1000));
    }

    @Test
    void getOwnSumReturnsSumForUserToken() throws Exception {
        Account account = new Account();
        account.setLogin("ivanov");
        account.setSum(1000);
        when(accountService.getByLogin("ivanov")).thenReturn(account);

        mockMvc.perform(get("/api/accounts/ivanov/sum"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sum").value(1000));
    }

    @Test
    void getOtherSumForbiddenForUserToken() throws Exception {
        mockMvc.perform(get("/api/accounts/petrov/sum"))
                .andExpect(status().isForbidden());

        verify(accountService, never()).getByLogin("petrov");
    }

    @Test
    void changeSumForbiddenForUserToken() throws Exception {
        mockMvc.perform(post("/api/accounts/ivanov/sum").param("delta", "100"))
                .andExpect(status().isForbidden());

        verify(accountService, never()).changeSum(org.mockito.ArgumentMatchers.anyString(), anyInt());
    }

    @Test
    void changeSumAllowedForServiceToken() throws Exception {
        Jwt serviceJwt = Jwt.withTokenValue("service-token")
                .header("alg", "none")
                .claim("client_id", "cash-client")
                .claim("azp", "cash-client")
                .claim("scope", "accounts")
                .build();
        SecurityContextHolder.getContext()
                .setAuthentication(new JwtAuthenticationToken(serviceJwt));

        mockMvc.perform(post("/api/accounts/ivanov/sum").param("delta", "100"))
                .andExpect(status().isOk());

        verify(accountService).changeSum("ivanov", 100);
    }
}
package ru.yandex.practicum.accounts;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.yandex.practicum.accounts.controller.AccountController;
import ru.yandex.practicum.accounts.model.Account;
import ru.yandex.practicum.accounts.service.AccountService;

import java.time.LocalDate;

import static org.mockito.Mockito.when;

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
        "spring.security.oauth2.client.provider.keycloak.token-uri=http://localhost:9999/token"
})
public abstract class ContractBaseTest {

    @Autowired
    private AccountController accountController;

    @MockitoBean
    private AccountService accountService;

    @BeforeEach
    public void setup() {
        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .claim("preferred_username", "ivanov")
                .build();
        SecurityContextHolder.getContext()
                .setAuthentication(new JwtAuthenticationToken(jwt));

        Account account = new Account();
        account.setLogin("ivanov");
        account.setName("Иванов Иван");
        account.setBirthdate(LocalDate.of(1990, 1, 1));
        account.setSum(1000);

        when(accountService.getByLogin("ivanov")).thenReturn(account);

        RestAssuredMockMvc.standaloneSetup(accountController);
    }

    @AfterEach
    public void tearDown() {
        SecurityContextHolder.clearContext();
    }
}
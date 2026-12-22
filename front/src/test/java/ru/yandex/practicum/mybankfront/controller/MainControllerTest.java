package ru.yandex.practicum.mybankfront.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class MainControllerTest {

    private MockRestServiceServer server;
    private MainController controller;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://gateway");
        server = MockRestServiceServer.bindTo(builder).build();
        controller = new MainController(builder.build(), new ObjectMapper());
    }

    @Test
    void updateAccountRejectsBlankName() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.updateAccount("   ", "1990-01-01", authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("errors"))
                .isEqualTo(List.of("Фамилия и имя обязательны"));
        server.verify();
    }

    @Test
    void updateAccountRejectsUnderageUser() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.updateAccount("Иванов Иван", LocalDate.now().minusYears(10).toString(),
                authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("errors"))
                .isEqualTo(List.of("Возраст должен быть старше 18 лет"));
        server.verify();
    }

    @Test
    void updateAccountRejectsInvalidBirthdate() {
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.updateAccount("Иванов Иван", "not-a-date", authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("errors"))
                .isEqualTo(List.of("Некорректная дата рождения"));
        server.verify();
    }

    @Test
    void cashShowsCleanMessageForNestedErrorJson() {
        server.expect(requestTo("http://gateway/api/cash"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"status\":400,\"error\":\"Bad Request\","
                                + "\"message\":\"{\\\"message\\\":\\\"Недостаточно средств на счету\\\"}\"}"));
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.cash(9999, "GET", authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("errors"))
                .isEqualTo(List.of("Операция не выполнена: Недостаточно средств на счету"));
        server.verify();
    }

    @Test
    void cashSucceedsAndShowsInfoMessage() {
        server.expect(requestTo("http://gateway/api/cash"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess());
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.cash(100, "PUT", authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("info"))
                .isEqualTo("Положено 100 руб.");
        server.verify();
    }

    @Test
    void transferShowsErrorMessageFromService() {
        server.expect(requestTo("http://gateway/api/transfer"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.BAD_REQUEST)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Недостаточно средств на счету\"}"));
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.transfer("petrov", 9999, null, authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("errors"))
                .isEqualTo(List.of("Перевод не выполнен: Недостаточно средств на счету"));
        assertThat(ra.getFlashAttributes().get("transferRequestId")).isNotNull();
        server.verify();
    }

    @Test
    void transferFailureKeepsSameRequestIdForSafeRetry() {
        server.expect(requestTo("http://gateway/api/transfer"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"error\":\"Результат перевода не подтверждён\"}"));
        RedirectAttributesModelMap ra = new RedirectAttributesModelMap();

        controller.transfer("petrov", 100, "req-fixed", authorizedClient(), ra);

        assertThat(ra.getFlashAttributes().get("transferRequestId")).isEqualTo("req-fixed");
        server.verify();
    }

    @Test
    void indexKeepsFlashTransferRequestIdAfterFailure() {
        server.expect(requestTo("http://gateway/api/accounts/me"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://gateway/api/accounts/others"))
                .andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        org.springframework.ui.ExtendedModelMap model = new org.springframework.ui.ExtendedModelMap();
        model.addAttribute("transferRequestId", "req-fixed");

        String view = controller.index(authorizedClient(), model);

        assertThat(view).isEqualTo("main");
        assertThat(model.getAttribute("transferRequestId")).isEqualTo("req-fixed");
        server.verify();
    }

    private OAuth2AuthorizedClient authorizedClient() {
        ClientRegistration registration = ClientRegistration.withRegistrationId("keycloak")
                .clientId("front-client")
                .clientSecret("front-secret")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .authorizationUri("http://localhost:9090/auth")
                .tokenUri("http://localhost:9090/token")
                .build();
        OAuth2AccessToken token = new OAuth2AccessToken(
                OAuth2AccessToken.TokenType.BEARER,
                "test-token",
                Instant.now(),
                Instant.now().plusSeconds(300),
                Set.of("openid", "accounts", "cash", "transfer"));
        return new OAuth2AuthorizedClient(registration, "ivanov", token, null);
    }
}

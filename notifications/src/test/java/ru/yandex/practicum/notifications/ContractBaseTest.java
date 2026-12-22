package ru.yandex.practicum.notifications;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ru.yandex.practicum.notifications.controller.NotificationController;
import ru.yandex.practicum.notifications.service.NotificationService;

@WebMvcTest(controllers = NotificationController.class)
@AutoConfigureMockMvc(addFilters = false)
@TestPropertySource(properties = {
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.cloud.consul.config.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9999/dummy"
})
public abstract class ContractBaseTest {

    @Autowired
    private NotificationController notificationController;

    @MockitoBean
    private NotificationService notificationService;

    @BeforeEach
    void setup() {
        RestAssuredMockMvc.standaloneSetup(notificationController);
    }
}

package ru.yandex.practicum.transfer.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.yandex.practicum.transfer.config.SecurityConfig;
import ru.yandex.practicum.transfer.service.TransferService;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = TransferController.class)
@Import(SecurityConfig.class)
@TestPropertySource(properties = {
        "spring.cloud.consul.enabled=false",
        "spring.cloud.consul.discovery.enabled=false",
        "spring.cloud.consul.config.enabled=false",
        "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9999/dummy"
})
class TransferControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TransferService transferService;

    @Test
    void postTransferDelegatesToService() throws Exception {
        mockMvc.perform(post("/api/transfer")
                        .with(jwt()
                                .jwt(j -> j
                                        .claim("preferred_username", "ivanov")
                                        .claim("scope", "transfer"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_transfer")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"petrov\",\"value\":100}"))
                .andExpect(status().isOk());

        verify(transferService).transfer(eq("ivanov"), eq("petrov"), eq(100), anyString());
    }

    @Test
    void postTransferForwardsClientRequestId() throws Exception {
        mockMvc.perform(post("/api/transfer")
                        .with(jwt()
                                .jwt(j -> j
                                        .claim("preferred_username", "ivanov")
                                        .claim("scope", "transfer"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_transfer")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"petrov\",\"value\":100,\"requestId\":\"req-client-1\"}"))
                .andExpect(status().isOk());

        verify(transferService).transfer("ivanov", "petrov", 100, "req-client-1");
    }

    @Test
    void insufficientFundsReturns400() throws Exception {
        doThrow(new TransferService.InsufficientFundsException("Недостаточно средств"))
                .when(transferService).transfer(eq("ivanov"), eq("petrov"), eq(100), anyString());

        mockMvc.perform(post("/api/transfer")
                        .with(jwt()
                                .jwt(j -> j
                                        .claim("preferred_username", "ivanov")
                                        .claim("scope", "transfer"))
                                .authorities(new org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_transfer")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"login\":\"petrov\",\"value\":100}"))
                .andExpect(status().isBadRequest());
    }
}

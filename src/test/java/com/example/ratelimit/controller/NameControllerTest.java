package com.example.ratelimit.controller;

import com.example.ratelimit.config.RateLimitProperties;
import com.example.ratelimit.config.RateLimitProperties.Endpoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.Cache;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class NameControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RateLimitProperties rateLimitProperties;

    @Autowired
    private Cache rateLimitCache;

    @BeforeEach
    void beforeEach() {
        rateLimitCache.clear();
    }

    @Test
    @SuppressWarnings("java:S2925")
    void shouldAllowRequestsUpToLimitThenReturnServiceUnavailable() throws Exception {
        Endpoint endpoint = rateLimitProperties.endpoints().get("name-endpoint");
        int limit = endpoint.maxBlockRequests();
        int blockSeconds = endpoint.blockDurationSeconds();

        // faz 'limit' requisições que devem ser permitidas
        for (int i = 0; i < limit; i++) {
            mockMvc.perform(get("/name")).andExpect(status().isOk());
        }

        // as próximas devem ser 429
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(get("/name")).andExpect(status().isServiceUnavailable());
        }

        // espera o tempo de bloqueio expirar
        Thread.sleep(blockSeconds * 1010L);

        // após o tempo de bloqueio, a requisição deve ser permitida novamente
        mockMvc.perform(get("/name")).andExpect(status().isOk());
    }

}
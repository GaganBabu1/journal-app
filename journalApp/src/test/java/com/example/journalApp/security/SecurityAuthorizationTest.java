package com.example.journalApp.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import com.example.journalApp.controller.HealthCheck;
import com.example.journalApp.controller.ReflectionController;
import com.example.journalApp.service.AiReflectionService;

import static org.mockito.Mockito.mock;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "jwt.secret=test-secret-for-jwt-signing-that-is-at-least-sixty-four-bytes-long-for-hs512",
        "app.cors.allowed-origins=http://localhost:5173",
        "spring.data.mongodb.uri=mongodb://localhost:27017/journalapp-test"
})
class SecurityAuthorizationTest {

    @Autowired
    private FilterChainProxy securityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(
                        new HealthCheck(),
                        new ReflectionController(mock(AiReflectionService.class)))
                .addFilters(securityFilterChain)
                .build();
    }

    @Test
    void actuatorAndReflectionEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/reflections"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyConfiguredHealthCheckPathIsPublic() throws Exception {
        mockMvc.perform(get("/health-check"))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
        mockMvc.perform(get("/health"))
                .andExpect(status().isUnauthorized());
    }
}

package com.example.journalApp.security;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ApiRateLimitingFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void limitsAuthenticationRequestsByRemoteIpAndIgnoresUntrustedForwardedHeaders() throws Exception {
        ApiRateLimitingFilter filter = new ApiRateLimitingFilter(
                new InMemoryRateLimiter(10), 1, Duration.ofMinutes(1), 5, Duration.ofHours(1), "");

        MockHttpServletResponse first = send(filter, "/api/v1/auth/login", "POST", "198.51.100.10", "203.0.113.1");
        MockHttpServletResponse second = send(filter, "/api/v1/auth/register", "POST", "198.51.100.10", "203.0.113.2");

        assertThat(first.getStatus()).isNotEqualTo(429);
        assertThat(second.getStatus()).isEqualTo(429);
    }

    @Test
    void limitsReflectionGenerationByAuthenticatedUser() throws Exception {
        ApiRateLimitingFilter filter = new ApiRateLimitingFilter(
                new InMemoryRateLimiter(10), 10, Duration.ofMinutes(1), 1, Duration.ofHours(1), "");
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("user-a", null, List.of()));

        MockHttpServletResponse first =
                send(filter, "/api/reflections/generate", "POST", "198.51.100.10", null);
        MockHttpServletResponse second =
                send(filter, "/api/reflections/generate", "POST", "198.51.100.11", null);

        assertThat(first.getStatus()).isNotEqualTo(429);
        assertThat(second.getStatus()).isEqualTo(429);
    }

    @Test
    void trustsForwardedAddressOnlyWhenRemotePeerIsConfiguredAsProxy() throws Exception {
        ApiRateLimitingFilter filter = new ApiRateLimitingFilter(
                new InMemoryRateLimiter(10), 1, Duration.ofMinutes(1), 5, Duration.ofHours(1), "10.0.0.1");

        MockHttpServletResponse first = send(filter, "/api/v1/auth/login", "POST", "10.0.0.1", "198.51.100.10");
        MockHttpServletResponse second = send(filter, "/api/v1/auth/login", "POST", "10.0.0.1", "198.51.100.11");

        assertThat(first.getStatus()).isNotEqualTo(429);
        assertThat(second.getStatus()).isNotEqualTo(429);
    }

    private static MockHttpServletResponse send(
            ApiRateLimitingFilter filter,
            String path,
            String method,
            String remoteAddress,
            String forwardedFor) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setServletPath(path);
        request.setRequestURI(path);
        request.setRemoteAddr(remoteAddress);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);
        return response;
    }
}

package com.example.journalApp.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Duration;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ApiRateLimitingFilter extends OncePerRequestFilter {

    private final InMemoryRateLimiter rateLimiter;
    private final int authMaximumRequests;
    private final Duration authWindow;
    private final int reflectionMaximumRequests;
    private final Duration reflectionWindow;
    private final Set<String> trustedProxies;

    public ApiRateLimitingFilter(
            InMemoryRateLimiter rateLimiter,
            @Value("${app.rate-limit.auth.requests-per-window:10}") int authMaximumRequests,
            @Value("${app.rate-limit.auth.window:1m}") Duration authWindow,
            @Value("${app.rate-limit.reflections.requests-per-window:5}") int reflectionMaximumRequests,
            @Value("${app.rate-limit.reflections.window:1h}") Duration reflectionWindow,
            @Value("${app.rate-limit.trusted-proxies:}") String trustedProxies) {
        this.rateLimiter = rateLimiter;
        this.authMaximumRequests = authMaximumRequests;
        this.authWindow = authWindow;
        this.reflectionMaximumRequests = reflectionMaximumRequests;
        this.reflectionWindow = reflectionWindow;
        this.trustedProxies = Arrays.stream(trustedProxies.split(","))
                .map(String::trim)
                .filter(proxy -> !proxy.isEmpty())
                .collect(Collectors.toUnmodifiableSet());

        validateLimit(authMaximumRequests, authWindow);
        validateLimit(reflectionMaximumRequests, reflectionWindow);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String path = request.getServletPath();
        String key = null;
        int maximumRequests = 0;
        Duration window = null;

        if ("POST".equalsIgnoreCase(request.getMethod())
                && ("/api/v1/auth/login".equals(path) || "/api/v1/auth/register".equals(path))) {
            key = "auth:" + clientAddress(request);
            maximumRequests = authMaximumRequests;
            window = authWindow;
        } else if ("POST".equalsIgnoreCase(request.getMethod())
                && "/api/reflections/generate".equals(path)) {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null
                    && authentication.isAuthenticated()
                    && !(authentication instanceof AnonymousAuthenticationToken)) {
                key = "reflection:" + authentication.getName();
                maximumRequests = reflectionMaximumRequests;
                window = reflectionWindow;
            }
        }

        if (key != null && !rateLimiter.tryAcquire(key, maximumRequests, window)) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"success\":false,\"error\":\"Rate limit exceeded.\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String clientAddress(HttpServletRequest request) {
        String remoteAddress = request.getRemoteAddr();
        if (remoteAddress == null || remoteAddress.isBlank()) {
            return "unknown";
        }
        if (!trustedProxies.contains(remoteAddress)) {
            return remoteAddress;
        }

        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor == null || forwardedFor.isBlank()) {
            return remoteAddress;
        }
        String[] hops = forwardedFor.split(",");
        for (int i = hops.length - 1; i >= 0; i--) {
            String hop = hops[i].trim();
            if (!hop.isEmpty() && !trustedProxies.contains(hop)) {
                return hop;
            }
        }
        return remoteAddress;
    }

    private static void validateLimit(int maximumRequests, Duration window) {
        if (maximumRequests < 1 || maximumRequests > 100) {
            throw new IllegalArgumentException("Configured rate limit must be between 1 and 100 requests.");
        }
        if (window == null || window.isNegative() || window.isZero() || window.compareTo(Duration.ofDays(365)) > 0) {
            throw new IllegalArgumentException("Configured rate limit window must be positive and no longer than 365 days.");
        }
    }
}

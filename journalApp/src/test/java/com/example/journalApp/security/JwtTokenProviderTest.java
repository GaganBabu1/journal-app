package com.example.journalApp.security;

import com.example.journalApp.util.JwtTokenProvider;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtTokenProviderTest {

    @Test
    void rejectsMissingJwtSecretAtConstruction() {
        assertThatThrownBy(() -> new JwtTokenProvider("", 86_400_000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("jwt.secret must be configured.");
    }

    @Test
    void rejectsJwtSecretShorterThanHs512RequirementAtConstruction() {
        assertThatThrownBy(() -> new JwtTokenProvider("too-short", 86_400_000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("jwt.secret must be at least 64 characters for HS512");
    }

    @Test
    void legacyJwtUtilAlsoRejectsMissingSecretAtConstruction() {
        assertThatThrownBy(() -> new JwtUtil("", 86_400_000))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("jwt.secret must be configured.");
    }
}

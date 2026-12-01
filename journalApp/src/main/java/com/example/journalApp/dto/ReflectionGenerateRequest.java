package com.example.journalApp.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record ReflectionGenerateRequest(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotNull Boolean consentAccepted) {
}

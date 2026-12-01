package com.example.journalApp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record ReflectionSaveRequest(
        @NotNull LocalDate startDate,
        @NotNull LocalDate endDate,
        @NotBlank @Size(max = 5000) String summary,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 500) String> themes,
        @NotNull @Size(max = 10) List<@NotBlank @Size(max = 500) String> prompts) {
}

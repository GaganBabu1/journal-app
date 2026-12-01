package com.example.journalApp.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ReflectionResponse(
        String id,
        LocalDate startDate,
        LocalDate endDate,
        String summary,
        List<String> themes,
        List<String> prompts,
        Integer entryCount) {
}

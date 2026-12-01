package com.example.journalApp.dto;

import java.util.List;

public record SavedReflectionsResponse(
        List<ReflectionResponse> reflections,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean last) {
}

package com.example.journalApp.service;

import com.example.journalApp.ai.AiReflectionProvider;
import com.example.journalApp.dto.ReflectionGenerateRequest;
import com.example.journalApp.dto.ReflectionResponse;
import com.example.journalApp.dto.ReflectionSaveRequest;
import com.example.journalApp.dto.SavedReflectionsResponse;
import com.example.journalApp.entity.JournalEntry;
import com.example.journalApp.entity.Reflection;
import com.example.journalApp.repository.JournalEntryRepository;
import com.example.journalApp.repository.ReflectionRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AiReflectionService {

    private static final int MAX_ENTRIES = 30;
    private static final int MAX_ENTRY_CHARACTERS = 15_000;
    private static final int MAX_REFLECTION_PAGE_SIZE = 50;

    private final JournalEntryRepository journalEntryRepository;
    private final ReflectionRepository reflectionRepository;
    private final AiReflectionProvider aiReflectionProvider;

    public AiReflectionService(
            JournalEntryRepository journalEntryRepository,
            ReflectionRepository reflectionRepository,
            AiReflectionProvider aiReflectionProvider) {
        this.journalEntryRepository = journalEntryRepository;
        this.reflectionRepository = reflectionRepository;
        this.aiReflectionProvider = aiReflectionProvider;
    }

    public ReflectionResponse generate(String userId, ReflectionGenerateRequest request) {
        if (!Boolean.TRUE.equals(request.consentAccepted())) {
            throw new IllegalArgumentException("AI privacy consent is required.");
        }
        validateDateRange(request.startDate(), request.endDate());

        LocalDateTime startInclusive = request.startDate().atStartOfDay();
        LocalDateTime endExclusive = request.endDate().plusDays(1).atStartOfDay();
        List<JournalEntry> entries = journalEntryRepository
                .findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                        userId,
                        startInclusive,
                        endExclusive,
                        PageRequest.of(0, MAX_ENTRIES + 1, Sort.by(Sort.Direction.ASC, "date"))
                );

        if (entries.isEmpty()) {
            throw new IllegalArgumentException("No entries found in this date range.");
        }
        if (entries.size() > MAX_ENTRIES) {
            throw new IllegalArgumentException("Select a date range with no more than 30 entries.");
        }

        int characterCount = entries.stream()
                .mapToInt(entry -> length(entry.getTitle()) + length(entry.getContent()))
                .sum();
        if (characterCount > MAX_ENTRY_CHARACTERS) {
            throw new IllegalArgumentException("Selected entries exceed the 15,000 character limit.");
        }

        List<AiReflectionProvider.JournalText> journalText = entries.stream()
                .map(entry -> new AiReflectionProvider.JournalText(
                        entry.getDate() == null ? null : entry.getDate().toLocalDate(),
                        entry.getTitle(),
                        entry.getContent()))
                .toList();
        AiReflectionProvider.GeneratedReflection generated = aiReflectionProvider.generate(journalText);

        return new ReflectionResponse(
                null,
                request.startDate(),
                request.endDate(),
                generated.summary(),
                generated.themes(),
                generated.prompts(),
                entries.size()
        );
    }

    public ReflectionResponse save(String userId, ReflectionSaveRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("A reflection is required.");
        }
        validateDateRange(request.startDate(), request.endDate());

        String summary = request.summary();
        if (summary == null || summary.isBlank() || summary.length() > 5000) {
            throw new IllegalArgumentException("Summary must contain 1 to 5000 characters.");
        }
        validateReflectionItems(request.themes(), "Themes");
        validateReflectionItems(request.prompts(), "Prompts");

        Reflection reflection = new Reflection();
        reflection.setUserId(userId);
        reflection.setStartDate(request.startDate());
        reflection.setEndDate(request.endDate());
        reflection.setSummary(summary.trim());
        reflection.setThemes(List.copyOf(request.themes()));
        reflection.setPrompts(List.copyOf(request.prompts()));
        reflection.setCreatedAt(Instant.now());

        Reflection saved = reflectionRepository.save(reflection);
        return toResponse(saved);
    }

    public SavedReflectionsResponse listSaved(String userId, int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must be zero or greater.");
        }
        if (size < 1 || size > MAX_REFLECTION_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and 50.");
        }

        Page<Reflection> results = reflectionRepository.findByUserId(
                userId,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        );
        return new SavedReflectionsResponse(
                results.getContent().stream().map(AiReflectionService::toResponse).toList(),
                results.getNumber(),
                results.getSize(),
                results.getTotalElements(),
                results.getTotalPages(),
                results.isLast()
        );
    }

    private static void validateDateRange(LocalDate startDate, LocalDate endDate) {
        if (startDate == null || endDate == null || startDate.isAfter(endDate) || endDate.equals(LocalDate.MAX)) {
            throw new IllegalArgumentException("A valid start and end date are required.");
        }
    }

    private static int length(String value) {
        return value == null ? 0 : value.length();
    }

    private static void validateReflectionItems(List<String> items, String label) {
        if (items == null || items.size() > 10) {
            throw new IllegalArgumentException(label + " must contain no more than 10 items.");
        }
        if (items.stream().anyMatch(item -> item == null || item.isBlank() || item.length() > 500)) {
            throw new IllegalArgumentException(label + " items must contain 1 to 500 characters.");
        }
    }

    private static ReflectionResponse toResponse(Reflection reflection) {
        return new ReflectionResponse(
                reflection.getId() == null ? null : reflection.getId().toString(),
                reflection.getStartDate(),
                reflection.getEndDate(),
                reflection.getSummary(),
                reflection.getThemes(),
                reflection.getPrompts(),
                null
        );
    }
}

package com.example.journalApp.service;

import com.example.journalApp.ai.AiReflectionProvider;
import com.example.journalApp.dto.ReflectionGenerateRequest;
import com.example.journalApp.dto.ReflectionResponse;
import com.example.journalApp.dto.ReflectionSaveRequest;
import com.example.journalApp.dto.SavedReflectionsResponse;
import com.example.journalApp.entity.JournalEntry;
import com.example.journalApp.entity.Reflection;
import com.example.journalApp.exception.AiProviderTimeoutException;
import com.example.journalApp.repository.JournalEntryRepository;
import com.example.journalApp.repository.ReflectionRepository;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.mock;

class AiReflectionServiceTest {

    private JournalEntryRepository journalEntryRepository;
    private ReflectionRepository reflectionRepository;
    private AiReflectionProvider provider;
    private AiReflectionService service;

    @BeforeEach
    void setUp() {
        journalEntryRepository = mock(JournalEntryRepository.class);
        reflectionRepository = mock(ReflectionRepository.class);
        provider = mock(AiReflectionProvider.class);
        service = new AiReflectionService(journalEntryRepository, reflectionRepository, provider);
    }

    @Test
    void rejectsMissingConsentWithoutQueryingEntriesOrCallingProvider() {
        ReflectionGenerateRequest request = new ReflectionGenerateRequest(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                false
        );

        assertThatThrownBy(() -> service.generate("user-a", request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("AI privacy consent is required.");
        verify(journalEntryRepository, never()).findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                any(), any(), any(), any());
        verify(provider, never()).generate(any());
    }

    @Test
    void rejectsEmptyRange() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 7);
        when(journalEntryRepository.findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                eq("user-a"), any(), any(), any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.generate("user-a", new ReflectionGenerateRequest(start, end, true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No entries found in this date range.");
        verify(provider, never()).generate(any());
    }

    @Test
    void scopesRangeQueryToAuthenticatedUserAndReturnsStructuredPreview() {
        LocalDate start = LocalDate.of(2026, 2, 1);
        LocalDate end = LocalDate.of(2026, 2, 3);
        JournalEntry entry = new JournalEntry("Title", "A journal entry", "user-a");
        entry.setDate(LocalDateTime.of(2026, 2, 2, 10, 0));
        when(journalEntryRepository.findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                eq("user-a"), eq(start.atStartOfDay()), eq(end.plusDays(1).atStartOfDay()), any(Pageable.class)))
                .thenReturn(List.of(entry));
        when(provider.generate(any())).thenReturn(new AiReflectionProvider.GeneratedReflection(
                "A thoughtful week.", List.of("Growth"), List.of("What felt meaningful?")
        ));

        var response = service.generate("user-a", new ReflectionGenerateRequest(start, end, true));

        assertThat(response.summary()).isEqualTo("A thoughtful week.");
        assertThat(response.themes()).containsExactly("Growth");
        assertThat(response.prompts()).containsExactly("What felt meaningful?");
        assertThat(response.entryCount()).isEqualTo(1);
        verify(journalEntryRepository).findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                eq("user-a"), eq(start.atStartOfDay()), eq(end.plusDays(1).atStartOfDay()), any(Pageable.class));
        verify(provider).generate(any());
    }

    @Test
    void rejectsMoreThanThirtyEntriesBeforeCallingProvider() {
        List<JournalEntry> entries = new ArrayList<>();
        for (int i = 0; i < 31; i++) {
            entries.add(new JournalEntry("Title", "Content", "user-a"));
        }
        when(journalEntryRepository.findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                any(), any(), any(), any())).thenReturn(entries);

        assertThatThrownBy(() -> service.generate("user-a", new ReflectionGenerateRequest(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Select a date range with no more than 30 entries.");
        verify(provider, never()).generate(any());
    }

    @Test
    void rejectsMoreThanFifteenThousandCharactersBeforeCallingProvider() {
        JournalEntry entry = new JournalEntry("Title", "x".repeat(15_000), "user-a");
        when(journalEntryRepository.findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                any(), any(), any(), any())).thenReturn(List.of(entry));

        assertThatThrownBy(() -> service.generate("user-a", new ReflectionGenerateRequest(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1), true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Selected entries exceed the 15,000 character limit.");
        verify(provider, never()).generate(any());
    }

    @Test
    void propagatesProviderTimeoutForGatewayTimeoutMapping() {
        when(journalEntryRepository.findByUserIdAndDateGreaterThanEqualAndDateLessThan(
                any(), any(), any(), any())).thenReturn(List.of(new JournalEntry("Title", "Content", "user-a")));
        when(provider.generate(any())).thenThrow(new AiProviderTimeoutException("Timed out.", null));

        assertThatThrownBy(() -> service.generate("user-a", new ReflectionGenerateRequest(
                LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 1), true)))
                .isInstanceOf(AiProviderTimeoutException.class);
    }

    @Test
    void savesEditedReflectionForAuthenticatedUser() {
        ReflectionSaveRequest request = new ReflectionSaveRequest(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                " A summary ",
                List.of("Theme"),
                List.of("Prompt")
        );
        when(reflectionRepository.save(any(Reflection.class))).thenAnswer(invocation -> {
            Reflection reflection = invocation.getArgument(0);
            reflection.setId(new ObjectId());
            return reflection;
        });

        var response = service.save("user-a", request);

        assertThat(response.id()).isNotBlank();
        assertThat(response.summary()).isEqualTo("A summary");
        verify(reflectionRepository).save(org.mockito.ArgumentMatchers.argThat(reflection ->
                reflection.getUserId().equals("user-a")
                        && reflection.getStartDate().equals(request.startDate())
                        && reflection.getEndDate().equals(request.endDate())
                        && reflection.getCreatedAt() != null));
    }

    @Test
    void saveRejectsNullListsAndOversizedContentBeforePersistence() {
        ReflectionSaveRequest nullThemes = new ReflectionSaveRequest(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                "A summary",
                null,
                List.of("Prompt")
        );
        ReflectionSaveRequest oversizedSummary = new ReflectionSaveRequest(
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                "x".repeat(5001),
                List.of("Theme"),
                List.of("Prompt")
        );

        assertThatThrownBy(() -> service.save("user-a", nullThemes))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.save("user-a", oversizedSummary))
                .isInstanceOf(IllegalArgumentException.class);
        verify(reflectionRepository, never()).save(any(Reflection.class));
    }

    @Test
    void listsSavedReflectionsForAuthenticatedUserNewestFirst() {
        Reflection reflection = new Reflection();
        reflection.setId(new ObjectId());
        reflection.setUserId("user-a");
        reflection.setStartDate(LocalDate.of(2026, 1, 1));
        reflection.setEndDate(LocalDate.of(2026, 1, 7));
        reflection.setSummary("A saved summary.");
        reflection.setThemes(List.of("Growth"));
        reflection.setPrompts(List.of("What felt meaningful?"));
        Pageable pageable = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
        when(reflectionRepository.findByUserId(eq("user-a"), any(Pageable.class)))
                        .thenReturn(new PageImpl<>(List.of(reflection), pageable, 1));

        SavedReflectionsResponse response = service.listSaved("user-a", 0, 10);

        assertThat(response.reflections()).containsExactly(new ReflectionResponse(
                        reflection.getId().toString(),
                        reflection.getStartDate(),
                        reflection.getEndDate(),
                        reflection.getSummary(),
                        reflection.getThemes(),
                        reflection.getPrompts(),
                        null
        ));
        assertThat(response.totalElements()).isEqualTo(1);
        assertThat(response.last()).isTrue();
        var pageableCaptor = forClass(Pageable.class);
        verify(reflectionRepository).findByUserId(eq("user-a"), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getSort().getOrderFor("createdAt").getDirection())
                        .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void rejectsSavedReflectionPageSizesOverLimit() {
        assertThatThrownBy(() -> service.listSaved("user-a", 0, 51))
                        .isInstanceOf(IllegalArgumentException.class)
                        .hasMessage("Page size must be between 1 and 50.");
        verify(reflectionRepository, never()).findByUserId(any(), any(Pageable.class));
    }

    @Test
    void rejectsInvalidDateRange() {
        assertThatThrownBy(() -> service.generate("user-a", new ReflectionGenerateRequest(
                LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 1), true)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("A valid start and end date are required.");
    }
}

package com.example.journalApp.controller;

import com.example.journalApp.entity.JournalEntry;
import com.example.journalApp.service.JournalEntryService;
import com.example.journalApp.dto.JournalEntryDTO;
import org.bson.types.ObjectId;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class JournalEntryControllerTest {

    @Mock
    private JournalEntryService journalEntryService;

    @InjectMocks
    private JournalEntryController journalEntryController;

    @Test
    public void getAllEntries_ReturnsPagedResults() throws Exception {
        String userId = "user123";
        JournalEntry e = new JournalEntry("Title", "Content", userId);
        e.setId(new ObjectId());
        e.setCreatedAt(LocalDateTime.now());

        when(journalEntryService.getAllByUserId(userId, 0, 10)).thenReturn(new PageImpl<>(List.of(e)));

        var resp = journalEntryController.getAllEntries(authentication(userId), 0, 10, null);
        assertThat(resp.getStatusCode().value()).isEqualTo(200);
        var body = resp.getBody();
        assertThat(body).isNotNull();
    }

    @Test
    void updateReturnsForbiddenAndDoesNotSaveAnotherUsersEntry() {
        ObjectId id = new ObjectId();
        JournalEntry entry = new JournalEntry("Original", "Private content", "user-b");
        entry.setId(id);
        when(journalEntryService.findById(id)).thenReturn(Optional.of(entry));
        JournalEntryDTO update = new JournalEntryDTO();
        update.setTitle("Changed");

        var response = journalEntryController.updateJournalEntryById(id, update, authentication("user-a"));

        assertThat(response.getStatusCode().value()).isEqualTo(403);
        verify(journalEntryService, never()).saveEntry(any(JournalEntry.class));
        assertThat(entry.getTitle()).isEqualTo("Original");
    }

    @Test
    void updateReturnsUnauthorizedWithoutAuthentication() {
        var response = journalEntryController.updateJournalEntryById(new ObjectId(), new JournalEntryDTO(), null);

        assertThat(response.getStatusCode().value()).isEqualTo(401);
        verifyNoInteractions(journalEntryService);
    }

    private static UsernamePasswordAuthenticationToken authentication(String userId) {
        return UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
    }
}

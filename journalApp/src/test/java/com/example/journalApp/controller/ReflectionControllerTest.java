package com.example.journalApp.controller;

import com.example.journalApp.dto.ReflectionResponse;
import com.example.journalApp.dto.SavedReflectionsResponse;
import com.example.journalApp.exception.AiProviderException;
import com.example.journalApp.exception.AiProviderTimeoutException;
import com.example.journalApp.exception.GlobalExceptionHandler;
import com.example.journalApp.service.AiReflectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ReflectionControllerTest {

    private final AiReflectionService service = mock(AiReflectionService.class);
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        reset(service);
        mockMvc = MockMvcBuilders.standaloneSetup(new ReflectionController(service))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void generateReturnsStructuredPreviewForAuthenticatedPrincipal() throws Exception {
        ReflectionResponse response = new ReflectionResponse(
                null,
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                "A thoughtful week.",
                List.of("Growth"),
                List.of("What felt meaningful?"),
                2
        );
        when(service.generate(eq("user-a"), any())).thenReturn(response);

        mockMvc.perform(post("/api/reflections/generate")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2026-01-01",
                                  "endDate": "2026-01-07",
                                  "consentAccepted": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.summary").value("A thoughtful week."))
                .andExpect(jsonPath("$.themes[0]").value("Growth"))
                .andExpect(jsonPath("$.prompts[0]").value("What felt meaningful?"))
                .andExpect(jsonPath("$.entryCount").value(2));

        verify(service).generate(eq("user-a"), any());
    }

    @Test
    void saveReturnsCreatedReflectionForAuthenticatedPrincipal() throws Exception {
        ReflectionResponse response = new ReflectionResponse(
                "reflection-1",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                "Edited summary.",
                List.of("Growth"),
                List.of("What felt meaningful?"),
                null
        );
        when(service.save(eq("user-a"), any())).thenReturn(response);

        mockMvc.perform(post("/api/reflections")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2026-01-01",
                                  "endDate": "2026-01-07",
                                  "summary": "Edited summary.",
                                  "themes": ["Growth"],
                                  "prompts": ["What felt meaningful?"]
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("reflection-1"))
                .andExpect(jsonPath("$.summary").value("Edited summary."));

        verify(service).save(eq("user-a"), any());
    }

    @Test
    void listSavedReturnsOnlyTheAuthenticatedUsersPage() throws Exception {
        ReflectionResponse reflection = new ReflectionResponse(
                "reflection-1",
                LocalDate.of(2026, 1, 1),
                LocalDate.of(2026, 1, 7),
                "Edited summary.",
                List.of("Growth"),
                List.of("What felt meaningful?"),
                null
        );
        when(service.listSaved("user-a", 0, 10)).thenReturn(
                new SavedReflectionsResponse(List.of(reflection), 0, 10, 1, 1, true)
        );

        mockMvc.perform(get("/api/reflections")
                        .principal(authenticatedUser("user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reflections[0].summary").value("Edited summary."))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.last").value(true));

        verify(service).listSaved("user-a", 0, 10);
    }

    @Test
    void missingConsentReturnsBadRequest() throws Exception {
        when(service.generate(eq("user-a"), any()))
                .thenThrow(new IllegalArgumentException("AI privacy consent is required."));

        mockMvc.perform(post("/api/reflections/generate")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2026-01-01",
                                  "endDate": "2026-01-07",
                                  "consentAccepted": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("AI privacy consent is required."));
    }

    @Test
    void invalidDateRequestReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/reflections/generate")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "not-a-date",
                                  "endDate": "2026-01-07",
                                  "consentAccepted": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Request body contains invalid or missing values."));
    }

    @Test
    void invalidSavePayloadReturnsBadRequestBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/reflections")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "startDate": "2026-01-01",
                                  "endDate": "2026-01-07",
                                  "summary": " ",
                                  "themes": [" "],
                                  "prompts": ["A prompt"]
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Request validation failed."));

        verify(service, never()).save(any(), any());
    }

    @Test
    void oversizedReflectionFieldsReturnBadRequest() throws Exception {
        String request = """
                {
                  "startDate": "2026-01-01",
                  "endDate": "2026-01-07",
                  "summary": "%s",
                  "themes": ["Growth"],
                  "prompts": ["What felt meaningful?"]
                }
                """.formatted("x".repeat(5001));

        mockMvc.perform(post("/api/reflections")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Request validation failed."));

        verify(service, never()).save(any(), any());
    }

    @Test
    void providerTimeoutReturnsGatewayTimeout() throws Exception {
        when(service.generate(eq("user-a"), any()))
                .thenThrow(new AiProviderTimeoutException("timeout", null));

        mockMvc.perform(post("/api/reflections/generate")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.error").value("AI provider request timed out."));
    }

    @Test
    void malformedProviderResponseReturnsBadGateway() throws Exception {
        when(service.generate(eq("user-a"), any()))
                .thenThrow(new AiProviderException("malformed"));

        mockMvc.perform(post("/api/reflections/generate")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.error").value("AI provider request failed."));
    }

    @Test
    void unexpectedServerErrorDoesNotExposeExceptionMessage() throws Exception {
        when(service.generate(eq("user-a"), any())).thenThrow(new IllegalStateException("private detail"));

        mockMvc.perform(post("/api/reflections/generate")
                        .principal(authenticatedUser("user-a"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validRequest()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value("An unexpected error occurred."));
    }

    private static UsernamePasswordAuthenticationToken authenticatedUser(String userId) {
        return UsernamePasswordAuthenticationToken.authenticated(userId, null, List.of());
    }

    private static String validRequest() {
        return """
                {
                  "startDate": "2026-01-01",
                  "endDate": "2026-01-07",
                  "consentAccepted": true
                }
                """;
    }
}

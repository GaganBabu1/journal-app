package com.example.journalApp.ai;

import com.example.journalApp.exception.AiProviderException;
import com.example.journalApp.exception.AiProviderTimeoutException;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.http.HttpClient;
import java.net.http.HttpTimeoutException;
import java.net.SocketTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiCompatibleAiReflectionProvider implements AiReflectionProvider {

    private final RestClient restClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String apiKey;
    private final String model;

    public OpenAiCompatibleAiReflectionProvider(
            @Value("${ai.reflection.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${ai.reflection.api-key:}") String apiKey,
            @Value("${ai.reflection.model:gpt-4o-mini}") String model,
            @Value("${ai.reflection.timeout:15s}") Duration timeout) {
        this.apiKey = apiKey;
        this.model = model;

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(timeout);
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public GeneratedReflection generate(List<JournalText> entries) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new AiProviderException("AI provider is not configured.");
        }

        String journalText = formatEntries(entries);
        Map<String, Object> request = Map.of(
                "model", model,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of(
                                "role", "system",
                                "content", "Create a compassionate journal reflection using only the supplied entries. "
                                        + "Return a JSON object with a concise string summary, a themes array of strings, "
                                        + "and a prompts array of practical reflection questions. Do not diagnose or "
                                        + "make claims about the user's mental health."
                        ),
                        Map.of("role", "user", "content", journalText)
                )
        );

        try {
            String response = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + apiKey)
                    .body(request)
                    .retrieve()
                    .body(String.class);
            return parseResponse(response, objectMapper);
        } catch (ResourceAccessException exception) {
            if (isTimeout(exception)) {
                throw new AiProviderTimeoutException("AI provider request timed out.", exception);
            }
            throw new AiProviderException("AI provider request failed.", exception);
        } catch (RestClientException exception) {
            throw new AiProviderException("AI provider request failed.", exception);
        }
    }

    static GeneratedReflection parseResponse(String response, ObjectMapper objectMapper) {
        if (response == null || response.isBlank()) {
            throw new AiProviderException("AI provider returned an invalid response.");
        }
        try {
            JsonNode root = objectMapper.readTree(response);
            if (root == null) {
                throw new AiProviderException("AI provider returned an invalid response.");
            }
            JsonNode content = root.path("choices").path(0).path("message").path("content");
            if (!content.isTextual()) {
                throw new AiProviderException("AI provider returned an invalid response.");
            }

            JsonNode reflection = objectMapper.readTree(content.asText());
            JsonNode summary = reflection.get("summary");
            if (summary == null || !summary.isTextual() || summary.asText().isBlank()
                    || summary.asText().length() > 5000) {
                throw new AiProviderException("AI provider returned an invalid response.");
            }

            return new GeneratedReflection(
                    summary.asText().trim(),
                    readStringArray(reflection.get("themes")),
                    readStringArray(reflection.get("prompts"))
            );
        } catch (JsonProcessingException exception) {
            throw new AiProviderException("AI provider returned malformed JSON.", exception);
        }
    }

    private static List<String> readStringArray(JsonNode node) {
        if (node == null || !node.isArray()) {
            throw new AiProviderException("AI provider returned an invalid response.");
        }
        if (node.size() > 10) {
            throw new AiProviderException("AI provider returned an invalid response.");
        }

        List<String> values = new ArrayList<>();
        for (JsonNode value : node) {
            if (!value.isTextual() || value.asText().isBlank() || value.asText().length() > 500) {
                throw new AiProviderException("AI provider returned an invalid response.");
            }
            values.add(value.asText().trim());
        }
        return List.copyOf(values);
    }

    private static String formatEntries(List<JournalText> entries) {
        StringBuilder text = new StringBuilder();
        for (JournalText entry : entries) {
            text.append("Date: ").append(entry.date()).append('\n')
                    .append("Title: ").append(entry.title() == null ? "" : entry.title()).append('\n')
                    .append("Entry: ").append(entry.content() == null ? "" : entry.content()).append("\n\n");
        }
        return text.toString();
    }

    private static boolean isTimeout(Throwable exception) {
        for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
            if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                return true;
            }
        }
        return false;
    }
}

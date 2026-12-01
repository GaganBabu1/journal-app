package com.example.journalApp.ai;

import com.example.journalApp.exception.AiProviderException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenAiCompatibleAiReflectionProviderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void parsesStructuredChatCompletionResponse() {
        String response = """
                {
                  "choices": [{
                    "message": {
                      "content": "{\\"summary\\":\\"A thoughtful week.\\",\\"themes\\":[\\"Growth\\"],\\"prompts\\":[\\"What felt meaningful?\\"]}"
                    }
                  }]
                }
                """;

        AiReflectionProvider.GeneratedReflection result =
                OpenAiCompatibleAiReflectionProvider.parseResponse(response, objectMapper);

        assertThat(result.summary()).isEqualTo("A thoughtful week.");
        assertThat(result.themes()).containsExactly("Growth");
        assertThat(result.prompts()).containsExactly("What felt meaningful?");
    }

    @Test
    void rejectsMalformedProviderJson() {
        assertThatThrownBy(() -> OpenAiCompatibleAiReflectionProvider.parseResponse(
                "{\"choices\":[{\"message\":{\"content\":\"not json\"}}]}", objectMapper))
                .isInstanceOf(AiProviderException.class)
                .hasMessage("AI provider returned malformed JSON.");
    }

    @Test
    void rejectsMissingStructuredFields() {
        assertThatThrownBy(() -> OpenAiCompatibleAiReflectionProvider.parseResponse(
                "{\"choices\":[{\"message\":{\"content\":\"{\\\"summary\\\":\\\"A summary\\\"}\"}}]}",
                objectMapper))
                .isInstanceOf(AiProviderException.class)
                .hasMessage("AI provider returned an invalid response.");
    }
}

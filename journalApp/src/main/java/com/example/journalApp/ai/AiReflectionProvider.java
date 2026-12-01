package com.example.journalApp.ai;

import java.time.LocalDate;
import java.util.List;

public interface AiReflectionProvider {

    GeneratedReflection generate(List<JournalText> entries);

    record JournalText(LocalDate date, String title, String content) {
    }

    record GeneratedReflection(String summary, List<String> themes, List<String> prompts) {
    }
}

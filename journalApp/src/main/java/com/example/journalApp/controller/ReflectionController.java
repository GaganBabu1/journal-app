package com.example.journalApp.controller;

import com.example.journalApp.dto.ReflectionGenerateRequest;
import com.example.journalApp.dto.ReflectionResponse;
import com.example.journalApp.dto.ReflectionSaveRequest;
import com.example.journalApp.dto.SavedReflectionsResponse;
import com.example.journalApp.service.AiReflectionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reflections")
public class ReflectionController {

    private final AiReflectionService aiReflectionService;

    public ReflectionController(AiReflectionService aiReflectionService) {
        this.aiReflectionService = aiReflectionService;
    }

    @GetMapping
    public ResponseEntity<SavedReflectionsResponse> listSaved(
            Authentication authentication,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(aiReflectionService.listSaved(authentication.getName(), page, size));
    }

    @PostMapping("/generate")
    public ResponseEntity<ReflectionResponse> generate(
            @Valid @RequestBody ReflectionGenerateRequest request,
            Authentication authentication) {
        return ResponseEntity.ok(aiReflectionService.generate(authentication.getName(), request));
    }

    @PostMapping
    public ResponseEntity<ReflectionResponse> save(
            @Valid @RequestBody ReflectionSaveRequest request,
            Authentication authentication) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(aiReflectionService.save(authentication.getName(), request));
    }
}

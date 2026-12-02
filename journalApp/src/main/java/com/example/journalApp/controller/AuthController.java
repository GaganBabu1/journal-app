package com.example.journalApp.controller;

import com.example.journalApp.entity.User;
import com.example.journalApp.service.AuthService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<?> register(@jakarta.validation.Valid @RequestBody com.example.journalApp.dto.RegisterRequest request) {
        try {
            User user = authService.register(request.getName(), request.getEmail(), request.getPassword());
            com.example.journalApp.dto.UserResponse userResp = new com.example.journalApp.dto.UserResponse(
                    user.getId() != null ? user.getId().toString() : null,
                    user.getName(),
                    user.getEmail(),
                    user.getCreatedAt(),
                    user.getRoles()
            );
            com.example.journalApp.dto.AuthResponse resp = new com.example.journalApp.dto.AuthResponse(true, null, userResp);
            return ResponseEntity.status(HttpStatus.CREATED).body(resp);

        } catch (Exception e) {
            logger.error("Registration request failed", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Registration failed.");
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(error);
        }
    }

        @PostMapping("/login")
        public ResponseEntity<?> login(@jakarta.validation.Valid @RequestBody com.example.journalApp.dto.LoginRequest request) {
        try {
            String token = authService.login(request.getEmail(), request.getPassword());
            User user = authService.getUserByEmail(request.getEmail()).get();
            com.example.journalApp.dto.UserResponse userResp = new com.example.journalApp.dto.UserResponse(
                    user.getId() != null ? user.getId().toString() : null,
                    user.getName(),
                    user.getEmail(),
                    user.getCreatedAt(),
                    user.getRoles()
            );
            com.example.journalApp.dto.AuthResponse resp = new com.example.journalApp.dto.AuthResponse(true, token, userResp);
            return ResponseEntity.status(HttpStatus.OK).body(resp);

        } catch (Exception e) {
            logger.error("Login request failed", e);
            Map<String, String> error = new HashMap<>();
            error.put("error", "Invalid email or password.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(error);
        }
    }
}

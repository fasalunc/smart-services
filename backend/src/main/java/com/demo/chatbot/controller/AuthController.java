package com.demo.chatbot.controller;

import com.demo.chatbot.model.AppUser;
import com.demo.chatbot.model.Role;
import com.demo.chatbot.service.AuthService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank String password,
            Role role,
            Long professionalId) {}

    public record LoginRequest(@Email @NotBlank String email, @NotBlank String password) {}

    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest req) {
        Role role = req.role() == null ? Role.CUSTOMER : req.role();
        AppUser u = authService.register(req.email(), req.password(), role);
        String token = authService.issueToken(u);
        return ResponseEntity.ok(Map.of(
                "token", token,
                "userId", u.getId(),
                "role", u.getRole().name(),
                "email", u.getEmail()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest req) {
        authService.login(req.email(), req.password()); // validates credentials
        AppUser u = authService.resolve(req.email());
        String token = authService.issueToken(u);
        return ResponseEntity.ok(Map.of(
                "token", token,
                "userId", u.getId(),
                "role", u.getRole().name(),
                "email", u.getEmail()));
    }
}

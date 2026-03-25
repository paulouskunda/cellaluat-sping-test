package com.example.productapi.controller;

import com.example.productapi.dto.*;
import com.example.productapi.service.AuthService;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final AuthService authService;
    private final Tracer tracer;

    /**
     * POST /api/auth/login
     * Returns a JWT Bearer token on success.
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<JwtResponse>> login(
            @Valid @RequestBody LoginRequest request) {

        JwtResponse jwt = authService.login(request);
        return ResponseEntity.ok(enriched(ApiResponse.success(jwt, "Login successful")));
    }

    /**
     * POST /api/auth/register
     * Registers a new user. Roles default to ["USER"] if not supplied.
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<String>> register(
            @Valid @RequestBody RegisterRequest request) {

        String msg = authService.register(request);
        return ResponseEntity.ok(enriched(ApiResponse.success(msg, "Registration successful")));
    }

    // ─── Helpers ─────────────────────────────────────────────────

    private <T> ApiResponse<T> enriched(ApiResponse<T> response) {
        Span span = tracer.currentSpan();
        if (span != null) {
            response.setTraceId(span.context().traceId());
            response.setSpanId(span.context().spanId());
        }
        return response;
    }
}
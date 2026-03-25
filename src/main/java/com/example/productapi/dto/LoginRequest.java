package com.example.productapi.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.util.Set;

// ─── Login Request ───────────────────────────────────────────────
@Data
@NoArgsConstructor
@AllArgsConstructor
public class LoginRequest {

    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
}
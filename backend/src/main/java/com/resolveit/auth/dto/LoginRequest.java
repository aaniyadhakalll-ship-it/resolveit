package com.resolveit.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** Body of POST /api/auth/login. */
public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {
}

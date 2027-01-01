package com.resolveit.auth.dto;

import com.resolveit.user.dto.UserResponse;

import java.time.Instant;

/** Returned after register or login: the token to send on every request, and who you are. */
public record AuthResponse(String token, Instant expiresAt, UserResponse user) {
}

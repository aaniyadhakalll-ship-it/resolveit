package com.resolveit.user.dto;

import com.resolveit.user.Role;
import com.resolveit.user.User;

import java.time.Instant;

/** A user's public profile. Note what's missing: the password hash never leaves the server. */
public record UserResponse(Long id, String email, String fullName, Role role, boolean active, Instant createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole(),
                user.isActive(), user.getCreatedAt());
    }
}

package com.resolveit.user.dto;

import com.resolveit.user.Role;
import com.resolveit.user.User;

/** The small version of a user shown on tickets, comments and history ("Jordan Lee, Agent"). */
public record UserSummary(Long id, String fullName, Role role) {

    /** Null-safe: an unassigned ticket has no assignee. */
    public static UserSummary of(User user) {
        return user == null ? null : new UserSummary(user.getId(), user.getFullName(), user.getRole());
    }
}

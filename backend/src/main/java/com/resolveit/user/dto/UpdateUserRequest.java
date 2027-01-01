package com.resolveit.user.dto;

import com.resolveit.user.Role;

/** Body of PATCH /api/admin/users/{id}. Either field may be left out (null = don't change). */
public record UpdateUserRequest(Role role, Boolean active) {
}

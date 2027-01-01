package com.resolveit.user;

import com.resolveit.common.dto.PageResponse;
import com.resolveit.user.dto.UpdateUserRequest;
import com.resolveit.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only (enforced by the /api/admin/** rule in SecurityConfig and again in the service). */
@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Admin: users")
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final CurrentUserService currentUserService;

    public AdminUserController(AdminUserService adminUserService, CurrentUserService currentUserService) {
        this.adminUserService = adminUserService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    @Operation(summary = "List users, optionally filtered by role or searched by name/email")
    public PageResponse<UserResponse> list(@RequestParam(required = false) Role role,
                                           @RequestParam(required = false) String q,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return adminUserService.list(role, q, page, size, currentUserService.require());
    }

    @PatchMapping("/{id}")
    @Operation(summary = "Change a user's role and/or activate or deactivate them")
    public UserResponse update(@PathVariable Long id, @RequestBody UpdateUserRequest request) {
        return adminUserService.update(id, request, currentUserService.require());
    }
}

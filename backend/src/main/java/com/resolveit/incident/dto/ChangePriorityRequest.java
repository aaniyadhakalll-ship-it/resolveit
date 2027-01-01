package com.resolveit.incident.dto;

import com.resolveit.incident.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of PATCH /api/incidents/{id}/priority. A reason is always required for a manual change (FR-23). */
public record ChangePriorityRequest(
        @NotNull Priority priority,
        @NotBlank @Size(max = 1000) String reason) {
}

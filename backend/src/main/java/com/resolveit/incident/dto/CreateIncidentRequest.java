package com.resolveit.incident.dto;

import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/incidents (FR-10). Priority is NOT here: the engine decides it. */
public record CreateIncidentRequest(
        @NotBlank @Size(min = 5, max = 120) String title,
        @NotBlank @Size(min = 10, max = 5000) String description,
        @NotNull Long categoryId,
        @NotNull Severity severity,
        @NotNull ImpactScope impactScope) {
}

package com.resolveit.incident.dto;

import com.resolveit.incident.IncidentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of PATCH /api/incidents/{id}/status. Whether reason or resolutionNote is required depends
 * on the specific transition, so that's checked in the service, not with annotations here.
 */
public record ChangeStatusRequest(
        @NotNull IncidentStatus status,
        @Size(max = 1000) String reason,
        @Size(max = 5000) String resolutionNote) {
}

package com.resolveit.incident.dto;

import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.IncidentStatus;
import com.resolveit.incident.Priority;
import com.resolveit.incident.Severity;
import com.resolveit.user.dto.UserSummary;

import java.time.Instant;

/** One row in a ticket list. Deliberately small: no description, notes or history. */
public record IncidentSummaryResponse(
        Long id,
        String title,
        IncidentStatus status,
        Priority priority,
        Severity severity,
        ImpactScope impactScope,
        String categoryName,
        UserSummary reporter,
        UserSummary assignee,
        Instant createdAt,
        Instant updatedAt) {
}

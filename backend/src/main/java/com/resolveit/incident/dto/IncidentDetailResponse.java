package com.resolveit.incident.dto;

import com.resolveit.incident.ImpactScope;
import com.resolveit.incident.IncidentStatus;
import com.resolveit.incident.Priority;
import com.resolveit.incident.PrioritySource;
import com.resolveit.incident.Severity;
import com.resolveit.user.dto.UserSummary;

import java.time.Instant;
import java.util.List;

/**
 * Full ticket details.
 *
 * <p>{@code allowedTransitions} and {@code permissions} are computed on the server for the person
 * asking. The frontend uses them to decide which buttons to show, so the UI never offers an
 * action the server would refuse (no "fake buttons"). The server still re-checks every action.
 *
 * <p>Staff-only fields ({@code enginePriority}, {@code classificationRule}) are null for
 * employees, and null fields are left out of the JSON entirely.
 */
public record IncidentDetailResponse(
        Long id,
        String title,
        String description,
        IncidentStatus status,
        Priority priority,
        PrioritySource prioritySource,
        Priority enginePriority,
        String classificationRule,
        Severity severity,
        ImpactScope impactScope,
        Long categoryId,
        String categoryName,
        UserSummary reporter,
        UserSummary assignee,
        String resolutionNote,
        Instant createdAt,
        Instant updatedAt,
        Instant resolvedAt,
        Instant closedAt,
        List<IncidentStatus> allowedTransitions,
        Permissions permissions) {

    public record Permissions(
            boolean canComment,
            boolean canAddInternalNote,
            boolean canChangePriority,
            boolean canAssign) {
    }
}

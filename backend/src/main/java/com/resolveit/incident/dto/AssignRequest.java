package com.resolveit.incident.dto;

/** Body of PUT /api/incidents/{id}/assignee. {@code assigneeId: null} unassigns the ticket. */
public record AssignRequest(Long assigneeId) {
}

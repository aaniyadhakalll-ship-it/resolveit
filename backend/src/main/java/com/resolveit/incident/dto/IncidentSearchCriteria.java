package com.resolveit.incident.dto;

import com.resolveit.incident.IncidentStatus;
import com.resolveit.incident.Priority;

/**
 * Filters for GET /api/incidents.
 *
 * @param reportedByMe only tickets I reported (always on for employees)
 * @param queue        staff only: tickets assigned to me or unassigned
 * @param unassigned   staff only: tickets with no assignee
 * @param assigneeId   staff only: tickets assigned to this user
 * @param activeOnly   only tickets that still need work (open, in progress, pending)
 * @param q            free-text search in title and description
 */
public record IncidentSearchCriteria(
        IncidentStatus status,
        boolean activeOnly,
        Priority priority,
        Long categoryId,
        Long assigneeId,
        boolean unassigned,
        boolean queue,
        boolean reportedByMe,
        String q) {
}

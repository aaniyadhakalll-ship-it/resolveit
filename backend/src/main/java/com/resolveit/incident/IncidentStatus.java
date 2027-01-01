package com.resolveit.incident;

/** Where a ticket is in its lifecycle. Allowed moves are defined in {@link StatusTransitionPolicy}. */
public enum IncidentStatus {
    OPEN,
    IN_PROGRESS,
    PENDING,
    RESOLVED,
    CLOSED;

    /** "Open" in the reporting sense: still needs work. */
    public boolean isActive() {
        return this == OPEN || this == IN_PROGRESS || this == PENDING;
    }
}

package com.resolveit.audit;

/** The kinds of change recorded in a ticket's activity history (FR-40). */
public enum HistoryEventType {
    CREATED,
    STATUS_CHANGED,
    PRIORITY_CHANGED,
    ASSIGNMENT_CHANGED,
    RESOLUTION_ADDED
}

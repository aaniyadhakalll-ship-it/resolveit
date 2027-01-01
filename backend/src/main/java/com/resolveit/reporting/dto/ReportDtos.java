package com.resolveit.reporting.dto;

import com.resolveit.category.CategoryKind;
import com.resolveit.incident.Priority;

import java.time.LocalDate;

/** Response shapes for the reporting endpoints, grouped in one file because each is tiny. */
public final class ReportDtos {

    private ReportDtos() {
    }

    /** Headline numbers for the admin dashboard (FR-50). */
    public record Summary(
            long totalIncidents,
            long openIncidents,
            long unassignedOpenIncidents,
            long criticalIncidents,
            long criticalOpenIncidents,
            long resolvedIncidents,
            Double averageResolutionHours,
            long manualPriorityOverrides) {
    }

    public record PriorityCount(Priority priority, long count) {
    }

    public record CategoryCount(Long categoryId, String categoryName, CategoryKind kind, long count) {
    }

    /** One bar/point on the trend chart (FR-52). */
    public record TrendPoint(LocalDate periodStart, long created, long resolved) {
    }
}

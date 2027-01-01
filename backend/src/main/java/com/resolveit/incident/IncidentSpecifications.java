package com.resolveit.incident;

import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/**
 * Reusable search filters. Each method returns one "WHERE ..." condition; the service combines
 * the ones it needs with {@code Specification.allOf(...)} (= AND them together).
 */
final class IncidentSpecifications {

    private IncidentSpecifications() {
    }

    static Specification<Incident> reportedBy(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("reporter").get("id"), userId);
    }

    static Specification<Incident> hasStatus(IncidentStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    /** Still needs work: OPEN, IN_PROGRESS or PENDING. */
    static Specification<Incident> isActive() {
        return (root, query, cb) -> root.get("status")
                .in(IncidentStatus.OPEN, IncidentStatus.IN_PROGRESS, IncidentStatus.PENDING);
    }

    static Specification<Incident> hasPriority(Priority priority) {
        return (root, query, cb) -> cb.equal(root.get("priority"), priority);
    }

    static Specification<Incident> inCategory(Long categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    static Specification<Incident> assignedTo(Long userId) {
        return (root, query, cb) -> cb.equal(root.get("assignee").get("id"), userId);
    }

    static Specification<Incident> unassigned() {
        return (root, query, cb) -> cb.isNull(root.get("assignee"));
    }

    /** An agent's working queue: tickets assigned to them, or not assigned to anyone yet. */
    static Specification<Incident> inQueueOf(Long agentId) {
        return assignedTo(agentId).or(unassigned());
    }

    /** Case-insensitive search in title and description. */
    static Specification<Incident> textContains(String text) {
        String pattern = "%" + escapeLike(text.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("title")), pattern, '\\'),
                cb.like(cb.lower(root.get("description")), pattern, '\\'));
    }

    /** Stop users' "%" and "_" characters from acting as SQL wildcards. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}

package com.resolveit.incident;

import com.resolveit.category.IncidentCategory;
import com.resolveit.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.Objects;

/**
 * An IT support ticket.
 *
 * <p><b>Relationships:</b> {@code @ManyToOne} means "many incidents point to one category / one
 * reporter / one assignee". In the database that's a foreign-key column (e.g. {@code reporter_id}).
 * {@code FetchType.LAZY} means Hibernate loads the related row only when we actually use it,
 * which avoids loading the whole database by accident.
 *
 * <p><b>Rules live elsewhere:</b> this class only changes its own fields. Decisions such as "is
 * this status change allowed?" and "who may do it?" live in {@link StatusTransitionPolicy} and
 * {@link IncidentService}, where they can be tested on their own.
 */
@Entity
@Table(name = "incidents")
public class Incident {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(nullable = false)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private IncidentCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Severity severity;

    @Enumerated(EnumType.STRING)
    @Column(name = "impact_scope", nullable = false, length = 20)
    private ImpactScope impactScope;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private IncidentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Priority priority;

    /** Copy of priority.rank() so the database can sort by urgency. */
    @Column(name = "priority_rank", nullable = false)
    private short priorityRank;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority_source", nullable = false, length = 20)
    private PrioritySource prioritySource;

    @Enumerated(EnumType.STRING)
    @Column(name = "engine_priority", nullable = false, length = 20)
    private Priority enginePriority;

    @Column(name = "classification_rule", nullable = false, length = 50)
    private String classificationRule;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assignee_id")
    private User assignee;

    @Column(name = "resolution_note")
    private String resolutionNote;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    /**
     * Optimistic locking: Hibernate adds "AND version = ?" to every UPDATE. If two agents edit the
     * same ticket at once, the second save fails instead of silently overwriting the first.
     */
    @Version
    private long version;

    protected Incident() {
    }

    public Incident(String title,
                    String description,
                    IncidentCategory category,
                    Severity severity,
                    ImpactScope impactScope,
                    User reporter,
                    Priority enginePriority,
                    String classificationRule,
                    Instant createdAt) {
        this.title = title.trim();
        this.description = description.trim();
        this.category = Objects.requireNonNull(category);
        this.severity = Objects.requireNonNull(severity);
        this.impactScope = Objects.requireNonNull(impactScope);
        this.reporter = Objects.requireNonNull(reporter);
        this.status = IncidentStatus.OPEN;
        this.enginePriority = Objects.requireNonNull(enginePriority);
        this.classificationRule = Objects.requireNonNull(classificationRule);
        setPriority(enginePriority, PrioritySource.ENGINE);
        this.createdAt = Objects.requireNonNull(createdAt);
        this.updatedAt = createdAt;
    }

    // ----- state changes -----------------------------------------------------------------

    /** Move to a new status and keep the related timestamps correct. */
    public void moveTo(IncidentStatus newStatus, Instant now) {
        IncidentStatus previous = this.status;
        this.status = Objects.requireNonNull(newStatus);
        if (newStatus == IncidentStatus.RESOLVED) {
            this.resolvedAt = now;
        } else if (previous == IncidentStatus.RESOLVED && newStatus == IncidentStatus.IN_PROGRESS) {
            this.resolvedAt = null; // reopened: it is no longer resolved
        }
        if (newStatus == IncidentStatus.CLOSED) {
            this.closedAt = now;
        }
        touch(now);
    }

    public void recordResolutionNote(String note, Instant now) {
        this.resolutionNote = note.trim();
        touch(now);
    }

    public void changePriorityManually(Priority newPriority, Instant now) {
        setPriority(newPriority, PrioritySource.MANUAL);
        touch(now);
    }

    public void assignTo(User newAssignee, Instant now) {
        this.assignee = newAssignee; // null = unassigned
        touch(now);
    }

    public boolean isReportedBy(User user) {
        return reporter.sameAs(user);
    }

    public boolean isAssignedTo(User user) {
        return assignee != null && assignee.sameAs(user);
    }

    private void setPriority(Priority newPriority, PrioritySource source) {
        this.priority = Objects.requireNonNull(newPriority);
        this.priorityRank = newPriority.rank();
        this.prioritySource = source;
    }

    private void touch(Instant now) {
        this.updatedAt = now;
    }

    // ----- getters ----------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public IncidentCategory getCategory() {
        return category;
    }

    public Severity getSeverity() {
        return severity;
    }

    public ImpactScope getImpactScope() {
        return impactScope;
    }

    public IncidentStatus getStatus() {
        return status;
    }

    public Priority getPriority() {
        return priority;
    }

    public PrioritySource getPrioritySource() {
        return prioritySource;
    }

    public Priority getEnginePriority() {
        return enginePriority;
    }

    public String getClassificationRule() {
        return classificationRule;
    }

    public User getReporter() {
        return reporter;
    }

    public User getAssignee() {
        return assignee;
    }

    public String getResolutionNote() {
        return resolutionNote;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public long getVersion() {
        return version;
    }
}

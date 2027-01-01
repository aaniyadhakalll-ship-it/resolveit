package com.resolveit.audit;

import com.resolveit.incident.Incident;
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
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.Objects;

/**
 * One entry in a ticket's audit trail: who changed what, when.
 *
 * <p>Immutability is enforced three ways (see ADR 0005):
 * <ol>
 *   <li>{@code @Immutable}: Hibernate will never send an UPDATE for this entity.</li>
 *   <li>No setters: once built, the object cannot be changed in Java.</li>
 *   <li>{@link IncidentHistoryRepository} exposes only save and find, with no update or delete.</li>
 * </ol>
 */
@Entity
@Immutable
@Table(name = "incident_history")
public class IncidentHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "incident_id", nullable = false, updatable = false)
    private Incident incident;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "actor_id", nullable = false, updatable = false)
    private User actor;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30, updatable = false)
    private HistoryEventType eventType;

    @Column(name = "field_name", length = 30, updatable = false)
    private String fieldName;

    @Column(name = "old_value", length = 255, updatable = false)
    private String oldValue;

    @Column(name = "new_value", length = 255, updatable = false)
    private String newValue;

    @Column(updatable = false)
    private String reason;

    /** Internal events (e.g. priority changes) are hidden from employees. */
    @Column(nullable = false, updatable = false)
    private boolean internal;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected IncidentHistory() {
    }

    public IncidentHistory(Incident incident, User actor, HistoryEventType eventType, String fieldName,
                           String oldValue, String newValue, String reason, boolean internal, Instant createdAt) {
        this.incident = Objects.requireNonNull(incident);
        this.actor = Objects.requireNonNull(actor);
        this.eventType = Objects.requireNonNull(eventType);
        this.fieldName = fieldName;
        this.oldValue = truncate(oldValue);
        this.newValue = truncate(newValue);
        this.reason = reason;
        this.internal = internal;
        this.createdAt = Objects.requireNonNull(createdAt);
    }

    private static String truncate(String value) {
        return value == null || value.length() <= 255 ? value : value.substring(0, 252) + "...";
    }

    public Long getId() {
        return id;
    }

    public Incident getIncident() {
        return incident;
    }

    public User getActor() {
        return actor;
    }

    public HistoryEventType getEventType() {
        return eventType;
    }

    public String getFieldName() {
        return fieldName;
    }

    public String getOldValue() {
        return oldValue;
    }

    public String getNewValue() {
        return newValue;
    }

    public String getReason() {
        return reason;
    }

    public boolean isInternal() {
        return internal;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

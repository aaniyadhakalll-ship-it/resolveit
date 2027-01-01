package com.resolveit.audit;

import com.resolveit.incident.Incident;
import com.resolveit.user.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

/**
 * The single place that writes audit history (ADR 0005).
 *
 * <p>{@code Propagation.MANDATORY} means "this method must be called from inside an existing
 * transaction, or it throws". That guarantees a history entry is always saved in the
 * <em>same</em> transaction as the change it describes: both are saved, or neither is.
 */
@Service
public class AuditService {

    private final IncidentHistoryRepository historyRepository;
    private final Clock clock;

    // Constructor injection: Spring sees this constructor and passes in the objects it needs.
    public AuditService(IncidentHistoryRepository historyRepository, Clock clock) {
        this.historyRepository = historyRepository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Incident incident, User actor, HistoryEventType type,
                       String field, String oldValue, String newValue, String reason, boolean internal) {
        record(incident, actor, type, field, oldValue, newValue, reason, internal, Instant.now(clock));
    }

    /** Same as above with an explicit time; used by the demo-data seeder to backdate events. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Incident incident, User actor, HistoryEventType type,
                       String field, String oldValue, String newValue, String reason, boolean internal,
                       Instant at) {
        historyRepository.save(new IncidentHistory(
                incident, actor, type, field, oldValue, newValue, blankToNull(reason), internal, at));
    }

    /** History for one ticket, oldest first. Employees don't get internal entries. */
    @Transactional(readOnly = true)
    public List<IncidentHistory> entriesFor(Long incidentId, boolean includeInternal) {
        return includeInternal
                ? historyRepository.findByIncidentIdOrderByIdAsc(incidentId)
                : historyRepository.findByIncidentIdAndInternalFalseOrderByIdAsc(incidentId);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}

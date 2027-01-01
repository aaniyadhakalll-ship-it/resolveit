package com.resolveit.audit;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * Append-only access to the audit trail.
 *
 * <p>Notice this extends the bare {@code Repository} interface, not {@code JpaRepository}.
 * {@code JpaRepository} would hand us {@code delete(...)} and {@code deleteAll()} for free, so we
 * only declare the two operations an audit log should have: add an entry, and read entries.
 * There is simply no method anywhere in the code that could edit or remove history.
 */
public interface IncidentHistoryRepository extends Repository<IncidentHistory, Long> {

    IncidentHistory save(IncidentHistory entry);

    @EntityGraph(attributePaths = "actor")
    List<IncidentHistory> findByIncidentIdOrderByIdAsc(Long incidentId);

    @EntityGraph(attributePaths = "actor")
    List<IncidentHistory> findByIncidentIdAndInternalFalseOrderByIdAsc(Long incidentId);
}

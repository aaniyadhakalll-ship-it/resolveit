package com.resolveit.comment;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentCommentRepository extends JpaRepository<IncidentComment, Long> {

    /** Every comment, internal notes included. For agents and admins. */
    @EntityGraph(attributePaths = "author")
    List<IncidentComment> findByIncidentIdOrderByCreatedAtAscIdAsc(Long incidentId);

    /** Public comments only. For employees. The database never even returns internal notes. */
    @EntityGraph(attributePaths = "author")
    List<IncidentComment> findByIncidentIdAndInternalFalseOrderByCreatedAtAscIdAsc(Long incidentId);
}

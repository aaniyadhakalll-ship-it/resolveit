package com.resolveit.incident;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

/**
 * Database access for incidents.
 *
 * <p>{@code JpaSpecificationExecutor} lets us build search queries from small reusable filter
 * pieces ({@link IncidentSpecifications}). {@code @EntityGraph} tells Hibernate to load the
 * category, reporter and assignee in the <em>same</em> SQL query, avoiding the "N+1 queries"
 * problem (1 query for the list + 1 extra query per row).
 */
public interface IncidentRepository extends JpaRepository<Incident, Long>, JpaSpecificationExecutor<Incident> {

    @Override
    @EntityGraph(attributePaths = {"category", "reporter", "assignee"})
    Page<Incident> findAll(Specification<Incident> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "reporter", "assignee"})
    Optional<Incident> findWithDetailsById(Long id);
}

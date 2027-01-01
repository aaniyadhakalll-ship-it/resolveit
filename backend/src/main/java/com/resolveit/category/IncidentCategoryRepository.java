package com.resolveit.category;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentCategoryRepository extends JpaRepository<IncidentCategory, Long> {

    List<IncidentCategory> findByActiveTrueOrderByNameAsc();

    List<IncidentCategory> findAllByOrderByNameAsc();

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}

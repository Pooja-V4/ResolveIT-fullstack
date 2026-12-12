package com.workdesk.repository;

import com.workdesk.entity.Priority;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link Priority} lookup entities.
 */
public interface PriorityRepository extends JpaRepository<Priority, Long> {

    Optional<Priority> findByPriorityNameIgnoreCase(String priorityName);

    boolean existsByPriorityNameIgnoreCase(String priorityName);

    List<Priority> findAllByOrderByPriorityIdAsc();
}

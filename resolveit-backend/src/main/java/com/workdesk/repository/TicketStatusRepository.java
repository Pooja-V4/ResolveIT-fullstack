package com.workdesk.repository;

import com.workdesk.entity.TicketStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data JPA repository for {@link TicketStatus} lookup entities.
 */
public interface TicketStatusRepository extends JpaRepository<TicketStatus, Long> {

    Optional<TicketStatus> findByStatusNameIgnoreCase(String statusName);

    boolean existsByStatusNameIgnoreCase(String statusName);

    List<TicketStatus> findAllByOrderByStatusIdAsc();
}

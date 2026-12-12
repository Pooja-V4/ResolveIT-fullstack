package com.workdesk.repository;

import com.workdesk.entity.TicketStatusHistory;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Spring Data JPA repository for immutable {@link TicketStatusHistory} records.
 */
public interface TicketStatusHistoryRepository extends JpaRepository<TicketStatusHistory, Long> {

    @EntityGraph(attributePaths = {"previousStatus", "newStatus", "changedByEmployee"})
    List<TicketStatusHistory> findByTicketTicketIdOrderByChangedAtAscHistoryIdAsc(Long ticketId);

    boolean existsByTicketTicketId(Long ticketId);

    boolean existsByChangedByEmployeeEmployeeId(Long employeeId);

    boolean existsByPreviousStatusStatusIdOrNewStatusStatusId(Long previousStatusId, Long newStatusId);
}
